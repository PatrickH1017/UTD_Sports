package edu.csc311.utdsports.stats;

import edu.csc311.utdsports.common.PlayEvent;
import edu.csc311.utdsports.common.PlayType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Everything we know about one game.
 *
 * @param runId         which producer run this game belongs to
 * @param lastSequence  the highest event number applied so far
 * @param waitingFor    event numbers below lastSequence that have not arrived: plays that are late or lost
 * @param teams         totals per team
 * @param officialScore the producer's final score; null until the game has ended
 * @param earlierRuns   runs these two teams have played before this one, so their leftover plays can be ignored
 */
public record GameStats(String runId, int lastSequence, SortedSet<Integer> waitingFor, Map<String, TeamStats> teams,
                        Map<String, Integer> officialScore, List<String> earlierRuns) {

    public GameStats {
        waitingFor = Collections.unmodifiableSortedSet(waitingFor == null ? new TreeSet<>() : new TreeSet<>(waitingFor));
        earlierRuns = earlierRuns == null ? List.of() : List.copyOf(earlierRuns);
    }

    static GameStats start(String runId) {
        return new GameStats(runId, 0, null, Map.of(), null, null);
    }

    /** A fresh scoreboard for a new game between the same teams. It remembers that this run is over. */
    GameStats startOver(String newRunId) {
        List<String> earlier = new ArrayList<>(earlierRuns);
        earlier.add(runId);
        return new GameStats(newRunId, 0, null, Map.of(), null, earlier);
    }

    /** Whether this event is already in the totals. A late play is not, even though later plays are. */
    boolean hasCounted(int sequence) {
        return sequence <= lastSequence && !waitingFor.contains(sequence);
    }

    GameStats apply(PlayEvent event) {
        Map<String, TeamStats> updated = new TreeMap<>(teams);
        if (event.type() != PlayType.GAME_END) {
            updated.put(event.team(), team(event.team()).add(event));
        }
        SortedSet<Integer> waiting = new TreeSet<>(waitingFor);
        waiting.remove(event.sequence());
        for (int skipped = lastSequence + 1; skipped < event.sequence(); skipped++) {
            waiting.add(skipped);
        }
        Map<String, Integer> official =
                event.type() == PlayType.GAME_END ? event.officialScore() : officialScore;
        return new GameStats(runId, Math.max(lastSequence, event.sequence()), waiting, updated, official, earlierRuns);
    }

    /** How many events we know exist but have not received. Should be 0 by the end of a game. */
    public int missing() {
        return waitingFor.size();
    }

    public TeamStats team(String name) {
        return teams.getOrDefault(name, TeamStats.EMPTY);
    }

    /** True when our totals agree with the producer's official final score and nothing was lost. */
    public boolean matches(Map<String, Integer> official) {
        return waitingFor.isEmpty() && official.entrySet().stream()
                .allMatch(entry -> team(entry.getKey()).points() == entry.getValue());
    }

    /** For example "HAWKS 14 - BEARS 10", in the order the game id lists the teams. */
    public String scoreLine(String gameId) {
        String[] names = gameId.split("-");
        return "%s %d - %s %d".formatted(
                names[0], team(names[0]).points(),
                names[1], team(names[1]).points());
    }
}

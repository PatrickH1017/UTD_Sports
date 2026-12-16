package edu.csc311.utdsports.stats;

import edu.csc311.utdsports.common.PlayEvent;

import java.util.Map;
import java.util.TreeMap;

/** The games found in ONE partition. Pure logic with no Kafka calls, so it is easy to test. */
public final class Scoreboard {

    public enum Outcome { APPLIED, DUPLICATE, OLD_GAME }

    private final Map<String, GameStats> games;

    public Scoreboard() {
        this(Map.of());
    }

    public Scoreboard(Map<String, GameStats> savedGames) {
        this.games = new TreeMap<>(savedGames);
    }

    public Outcome apply(PlayEvent event) {
        GameStats current = games.get(event.gameId());
        if (current == null) {
            current = GameStats.start(event.runId());
        } else if (current.earlierRuns().contains(event.runId())) {
            // A leftover play from a game that is already over. It must not replace the current score.
            return Outcome.OLD_GAME;
        } else if (!current.runId().equals(event.runId())) {
            current = current.startOver(event.runId());
        }
        // Kafka may deliver a message again after a failure, and counting it twice would corrupt totals.
        // A play that arrives out of order is different: its number is lower, but it hasn't been counted.
        if (current.hasCounted(event.sequence())) {
            return Outcome.DUPLICATE;
        }
        games.put(event.gameId(), current.apply(event));
        return Outcome.APPLIED;
    }

    public GameStats game(String gameId) {
        return games.get(gameId);
    }

    /** A copy, safe to hand to the snapshot store. */
    public Map<String, GameStats> games() {
        return new TreeMap<>(games);
    }
}

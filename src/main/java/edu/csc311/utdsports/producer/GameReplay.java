package edu.csc311.utdsports.producer;

import edu.csc311.utdsports.common.Json;
import edu.csc311.utdsports.common.PlayEvent;
import edu.csc311.utdsports.common.PlayType;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads a game that was really played, as the same events {@link GameSimulator} invents. Nothing downstream
 * knows the difference. The recordings are in src/main/resources/games/.
 */
public final class GameReplay {

    private record Play(PlayType type, String team, int yards, int points, String clock, String description) {
    }

    private record Recording(String gameId, Map<String, Integer> officialScore, List<Play> plays) {
    }

    private GameReplay() {
    }

    /**
     * @param name the file name without .json, for example "super-bowl-51"
     * @return every play in order, followed by a GAME_END carrying the real final score
     */
    public static List<PlayEvent> load(String runId, String name) {
        try (InputStream file = GameReplay.class.getResourceAsStream("/games/" + name + ".json")) {
            if (file == null) {
                throw new IllegalArgumentException("There is no recorded game called " + name);
            }
            Recording game = Json.MAPPER.readValue(file, Recording.class);
            List<PlayEvent> events = new ArrayList<>();
            for (Play play : game.plays()) {
                events.add(new PlayEvent(runId, game.gameId(), events.size() + 1, play.type(), play.team(),
                        play.yards(), play.points(), 0, null, play.clock(), play.description()));
            }
            events.add(new PlayEvent(runId, game.gameId(), events.size() + 1, PlayType.GAME_END, "", 0, 0, 0,
                    game.officialScore()));
            return events;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the recorded game " + name, e);
        }
    }
}

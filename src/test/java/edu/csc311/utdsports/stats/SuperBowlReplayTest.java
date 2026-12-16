package edu.csc311.utdsports.stats;

import edu.csc311.utdsports.common.PlayEvent;
import edu.csc311.utdsports.producer.GameReplay;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs a game that really happened through the stats code and compares the result with the real box score. */
class SuperBowlReplayTest {

    private static final String GAME = "FALCONS-PATRIOTS";

    private final List<PlayEvent> events = GameReplay.load("run1", "super-bowl-51");

    @Test
    void theFinalScoreIsVerified() {
        GameStats game = play(new Scoreboard(), events);

        assertEquals("FALCONS 28 - PATRIOTS 34", game.scoreLine(GAME));
        assertTrue(game.matches(game.officialScore()));
    }

    @Test
    void yardsPlaysAndTurnoversMatchTheRealBoxScore() {
        GameStats game = play(new Scoreboard(), events);

        assertEquals(new TeamStats(28, 344, 46, 1), game.team("FALCONS"));
        assertEquals(new TeamStats(34, 546, 93, 2), game.team("PATRIOTS"));
    }

    @Test
    void crashingAtTwentyEightToThreeStillEndsThirtyFourToTwentyEight(@TempDir Path directory) {
        Scoreboard beforeTheCrash = new Scoreboard();
        int read = 0;
        while (!score(beforeTheCrash).equals("FALCONS 28 - PATRIOTS 3")) {
            beforeTheCrash.apply(events.get(read++));
        }
        SnapshotStore store = new SnapshotStore(directory);
        store.save(0, new Snapshot("topic-A", read, beforeTheCrash.games()));

        Snapshot saved = store.load(0).orElseThrow();
        GameStats recovered = play(new Scoreboard(saved.games()),
                events.subList((int) saved.nextOffset(), events.size()));

        assertEquals(play(new Scoreboard(), events), recovered);
    }

    private static GameStats play(Scoreboard scoreboard, List<PlayEvent> plays) {
        plays.forEach(scoreboard::apply);
        return scoreboard.game(GAME);
    }

    private static String score(Scoreboard scoreboard) {
        GameStats game = scoreboard.game(GAME);
        return game == null ? "" : game.scoreLine(GAME);
    }
}

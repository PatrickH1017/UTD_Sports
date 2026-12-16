package edu.csc311.utdsports.common;

/** The kinds of plays a football game produces, whether it is simulated or replayed. */
public enum PlayType {
    RUN,
    PASS,
    INCOMPLETE,
    TOUCHDOWN,
    FIELD_GOAL,
    INTERCEPTION,
    FUMBLE,
    /** A touchdown by the team that did not have the ball, such as an interception run back. */
    RETURN_TOUCHDOWN,
    /** The kick after a touchdown: 1 point, or 0 if it misses. */
    EXTRA_POINT,
    /** A run or pass after a touchdown, instead of the kick: 2 points, or 0 if it fails. */
    TWO_POINT,
    /** Last event of a game. Carries the official final score so consumers can check their math. */
    GAME_END;

    /** Whether a box score counts this as one of the offense's plays. Kicks, conversions and returns are not. */
    public boolean isOffensivePlay() {
        return switch (this) {
            case RUN, PASS, INCOMPLETE, TOUCHDOWN, INTERCEPTION, FUMBLE -> true;
            case FIELD_GOAL, RETURN_TOUCHDOWN, EXTRA_POINT, TWO_POINT, GAME_END -> false;
        };
    }
}

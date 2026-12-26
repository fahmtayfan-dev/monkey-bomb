package com.zeyad.monkeybomb;

/** Wire format spoken between the phones. Every message is one JSON object. */
public final class Protocol {

    /** Nearby service id: has to be identical on every device. */
    public static final String SERVICE_ID = "com.zeyad.monkeybomb.v1";

    // client -> host
    public static final String HELLO = "HELLO";
    public static final String CUT = "CUT";
    public static final String TALK = "TALK";
    /** client asks again for its role data, in case it was still opening its screen */
    public static final String READY = "READY";

    // host -> client
    public static final String WELCOME = "WELCOME";
    public static final String ROSTER = "ROSTER";
    public static final String START = "START";
    public static final String ROLE = "ROLE";
    public static final String MODULE = "MODULE";
    public static final String VIEW_DEAF = "VIEW_DEAF";
    public static final String VIEW_MUTE = "VIEW_MUTE";
    public static final String VIEW_BLIND = "VIEW_BLIND";
    public static final String ACTION = "ACTION";
    public static final String STATE = "STATE";
    public static final String RESULT = "RESULT";
    public static final String EVENT = "EVENT";
    public static final String ERROR = "ERROR";

    // keys
    public static final String K_TYPE = "t";
    public static final String K_NAME = "name";
    public static final String K_SEAT = "seat";
    public static final String K_PLAYERS = "players";
    public static final String K_ROLE = "role";
    public static final String K_STAGE = "stage";
    public static final String K_SECONDS = "secs";
    public static final String K_STRIKES = "strikes";
    public static final String K_STRIKES_MAX = "strikesMax";
    public static final String K_STATUS = "status";
    public static final String K_CUT = "cut";
    public static final String K_INDEX = "index";
    public static final String K_SPEC = "spec";
    public static final String K_MODULE = "module";
    public static final String K_TITLE = "title";
    public static final String K_PROGRESS = "progress";
    public static final String K_KIND = "kind";
    public static final String K_DURATION = "duration";
    public static final String K_VALUE = "value";
    public static final String K_REASON = "reason";
    public static final String K_EVENT = "event";
    public static final String K_MS = "ms";
    public static final String K_MSG = "msg";
    public static final String K_TIMER = "timer";
    /** the electrician's number */
    public static final String K_PARITY = "parity";
    /** the keyholder's lock code */
    public static final String K_CODE = "code";

    public static final String STATUS_PLAYING = "PLAYING";
    public static final String STATUS_DEFUSED = "DEFUSED";
    public static final String STATUS_EXPLODED = "EXPLODED";

    private Protocol() {
    }
}

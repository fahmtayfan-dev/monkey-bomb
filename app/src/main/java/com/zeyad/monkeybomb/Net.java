package com.zeyad.monkeybomb;

import android.content.Context;

/** One connection manager shared by the lobby and the game screens. */
public final class Net {

    private static Net instance;
    private final NearbyConnectionManager manager;

    private Net(Context context) {
        manager = new NearbyConnectionManager(context.getApplicationContext());
    }

    public static synchronized Net get(Context context) {
        if (instance == null) {
            instance = new Net(context);
        }
        return instance;
    }

    public NearbyConnectionManager manager() {
        return manager;
    }
}

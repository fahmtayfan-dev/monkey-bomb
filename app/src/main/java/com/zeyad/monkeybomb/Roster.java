package com.zeyad.monkeybomb;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** The saved group: 3 to 6 players with stable ids, kept between sessions. */
public final class Roster {

    public static final int MIN_PLAYERS = 3;
    public static final int MAX_PLAYERS = 6;

    private static final String FILE = "monkeybomb_roster";
    private static final String KEY = "players";

    public static final class Player {
        public final String id;
        public String name;

        public Player(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private final SharedPreferences prefs;
    private final List<Player> players = new ArrayList<>();

    public Roster(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        load();
    }

    private void load() {
        players.clear();
        String raw = prefs.getString(KEY, "");
        if (raw == null || raw.isEmpty()) {
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                players.add(new Player(o.optString("id", "p" + i), o.optString("name", "")));
            }
        } catch (JSONException ignored) {
        }
    }

    public void save() {
        JSONArray array = new JSONArray();
        for (Player p : players) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", p.id);
                o.put("name", p.name);
            } catch (JSONException ignored) {
            }
            array.put(o);
        }
        prefs.edit().putString(KEY, array.toString()).apply();
    }

    public List<Player> players() {
        return players;
    }

    public int size() {
        return players.size();
    }

    /** Adds a player with a fresh id, or does nothing when the group is full. */
    public Player add(String name) {
        if (players.size() >= MAX_PLAYERS) {
            return null;
        }
        Player player = new Player("p" + System.currentTimeMillis() + "_" + players.size(), name);
        players.add(player);
        return player;
    }

    public void remove(int index) {
        if (index >= 0 && index < players.size()) {
            players.remove(index);
        }
    }

    public void rename(int index, String name) {
        if (index >= 0 && index < players.size()) {
            players.get(index).name = name;
        }
    }

    public void move(int from, int to) {
        if (from < 0 || to < 0 || from >= players.size() || to >= players.size() || from == to) {
            return;
        }
        Player player = players.remove(from);
        players.add(to, player);
    }

    /** Names must all be filled before a session can start. */
    public boolean valid() {
        if (players.size() < MIN_PLAYERS) {
            return false;
        }
        for (Player p : players) {
            if (p.name == null || p.name.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public List<String> names() {
        List<String> names = new ArrayList<>();
        for (Player p : players) {
            names.add(p.name);
        }
        return names;
    }
}

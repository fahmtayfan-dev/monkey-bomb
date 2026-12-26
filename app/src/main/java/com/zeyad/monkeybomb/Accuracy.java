package com.zeyad.monkeybomb;

/** How accurate a player was: the share of his actions that were right. */
public final class Accuracy {

    private Accuracy() {
    }

    public static int percent(int actions, int strikes) {
        if (actions <= 0) {
            return 0;
        }
        int right = Math.max(0, actions - Math.max(0, strikes));
        return Math.round(right * 100f / actions);
    }

    public static String line(String name, int actions, int strikes) {
        int right = Math.max(0, actions - Math.max(0, strikes));
        return name + " — دقة " + percent(actions, strikes) + "% (" + right + " صح من " + actions + ")";
    }

    /** The best of a group: the name with the highest accuracy, or null when nobody acted. */
    public static String best(java.util.List<String> names, java.util.List<int[]> numbers) {
        String bestName = null;
        int bestPercent = -1;
        int bestActions = 0;
        for (int i = 0; i < names.size() && i < numbers.size(); i++) {
            int[] pair = numbers.get(i);
            int actions = pair.length > 0 ? pair[0] : 0;
            int strikes = pair.length > 1 ? pair[1] : 0;
            int pct = percent(actions, strikes);
            if (actions > 0 && (pct > bestPercent || (pct == bestPercent && actions > bestActions))) {
                bestName = names.get(i);
                bestPercent = pct;
                bestActions = actions;
            }
        }
        return bestName;
    }
}

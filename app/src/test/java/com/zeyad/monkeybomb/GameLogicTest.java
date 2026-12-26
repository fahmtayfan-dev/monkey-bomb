package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Rules and wiring that do not need a phone: the module answers, the exact keys
 * the app sends, and the role rotation for 3 to 6 players.
 */
public class GameLogicTest {

    private static JSONObject action(String kind, int index, long duration, boolean value) {
        JSONObject a = new JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, kind);
            a.put(Protocol.K_INDEX, index);
            a.put(Protocol.K_DURATION, duration);
            a.put(Protocol.K_VALUE, value);
        } catch (Exception ignored) {
        }
        return a;
    }

    private static Wires.Color colorOf(String arabicName) {
        if (arabicName.contains("أحمر غامق")) {
            return Wires.Color.DARK_RED;
        }
        if (arabicName.contains("أزرق فاتح")) {
            return Wires.Color.LIGHT_BLUE;
        }
        if ("أحمر".equals(arabicName)) {
            return Wires.Color.RED;
        }
        if ("أزرق".equals(arabicName)) {
            return Wires.Color.BLUE;
        }
        if ("أصفر".equals(arabicName)) {
            return Wires.Color.YELLOW;
        }
        return Wires.Color.WHITE;
    }

    private static List<Wires.Wire> seenWires(Module.ViewSpec spec) {
        List<Wires.Wire> wires = new ArrayList<>();
        for (Module.Chip chip : spec.chips) {
            wires.add(Wires.create(colorOf(chip.label)));
        }
        return wires;
    }

    @Test
    public void wireRulesFollowTheManual() {
        // 1: more than one dark red -> the last light blue
        assertEquals(2, Wires.correctIndex(wires(Wires.Color.DARK_RED, Wires.Color.DARK_RED,
                Wires.Color.LIGHT_BLUE, Wires.Color.WHITE)));
        // 2: the last wire is yellow -> the first red
        assertEquals(0, Wires.correctIndex(wires(Wires.Color.RED, Wires.Color.WHITE, Wires.Color.YELLOW)));
        // 3: more than two blues -> the last blue
        assertEquals(1, Wires.correctIndex(wires(Wires.Color.BLUE, Wires.Color.BLUE,
                Wires.Color.LIGHT_BLUE, Wires.Color.WHITE)));
        // 4: no white at all -> the second wire
        assertEquals(1, Wires.correctIndex(wires(Wires.Color.BLUE, Wires.Color.RED, Wires.Color.DARK_RED)));
        // 5: exactly one red and one yellow -> the yellow
        assertEquals(2, Wires.correctIndex(wires(Wires.Color.RED, Wires.Color.WHITE, Wires.Color.YELLOW,
                Wires.Color.BLUE)));
        // 6: otherwise -> the last wire
        assertEquals(2, Wires.correctIndex(wires(Wires.Color.RED, Wires.Color.WHITE, Wires.Color.DARK_RED)));
    }

    private static List<Wires.Wire> wires(Wires.Color... colors) {
        List<Wires.Wire> list = new ArrayList<>();
        for (Wires.Color color : colors) {
            list.add(Wires.create(color));
        }
        return list;
    }

    /** A press built exactly like the app builds it has to reach the module. */
    @Test
    public void wiresAcceptTheRightPressAndRejectTheWrongOne() {
        Random random = new Random(11);
        WiresModule module = new WiresModule();
        module.generate(random, 3);
        int correct = Wires.correctIndex(seenWires(module.deafView()));
        assertEquals(Module.CORRECT, module.apply(action(Module.KIND_TAP, correct, 0, false)));

        WiresModule other = new WiresModule();
        other.generate(random, 3);
        List<Wires.Wire> wires = seenWires(other.deafView());
        int right = Wires.correctIndex(wires);
        int wrong = (right + 1) % wires.size();
        assertEquals(Module.WRONG, other.apply(action(Module.KIND_TAP, wrong, 0, false)));
    }

    @Test
    public void switchesAcceptTheFlipOrder() {
        Random random = new Random(3);
        SwitchesModule module = new SwitchesModule();
        module.generate(random, 2);
        // The manual gives the rule (lit lamps first, then the dark ones), so the order
        // is worked out from the lamps the deaf player reads out.
        boolean[] lamps = new boolean[4];
        for (String line : module.deafView().lines) {
            int at = line.indexOf("المفتاح ") + 8;
            if (at > 7 && at < line.length()) {
                int number = Integer.parseInt(line.substring(at, at + 1)) - 1;
                lamps[number] = line.contains("منوّر");
            }
        }
        java.util.List<Integer> seq = new java.util.ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (lamps[i]) {
                seq.add(i);
            }
        }
        for (int i = 0; i < 4; i++) {
            if (!lamps[i]) {
                seq.add(i);
            }
        }
        int[] order = new int[seq.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = seq.get(i);
        }
        boolean[] states = lamps.clone();
        assertTrue(order.length > 0);
        for (int index : order) {
            boolean value = !states[index];
            assertEquals(Module.CORRECT, module.apply(action(Module.KIND_TOGGLE, index, 0, value)));
            states[index] = value;
        }
        assertTrue(module.isSolved());
    }

    @Test
    public void symbolsAcceptTheColumnOrder() {
        Random random = new Random(5);
        SymbolsModule module = new SymbolsModule();
        module.generate(random, 2);
        List<Module.Chip> chips = module.deafView().chips;
        int[] column = columnFor(chips.get(0).glyph);
        assertTrue(column != null);
        for (int index : column) {
            assertEquals(Module.CORRECT, module.apply(action(Module.KIND_TAP, index, 0, false)));
        }
        assertTrue(module.isSolved());
    }

    @Test
    public void memoryColoursAcceptTheMappedPads() {
        Random random = new Random(9);
        MemoryModule module = new MemoryModule();
        module.generate(random, 2);
        int[][] tables = {{1, 3, 0, 2}, {2, 0, 3, 1}, {3, 1, 2, 0}};
        for (int round = 0; round < 3; round++) {
            for (Module.Chip chip : module.deafView().chips) {
                int pad = tables[round][colorIndex(chip.label)];
                assertEquals(Module.CORRECT, module.apply(action(Module.KIND_TAP, pad, 0, false)));
            }
        }
        assertTrue(module.isSolved());
    }

    @Test
    public void bigButtonAcceptsATapOrAHold() {
        Random random = new Random(13);
        boolean accepted = false;
        for (int i = 0; i < 30 && !accepted; i++) {
            BigButtonModule tap = new BigButtonModule();
            tap.generate(random, 2);
            BigButtonModule hold = new BigButtonModule();
            hold.generate(random, 2);
            accepted = tap.apply(action(Module.KIND_TAP, 0, 0, false)) == Module.CORRECT
                    || hold.apply(action(Module.KIND_HOLD, 0, 4000, true)) == Module.CORRECT;
        }
        assertTrue(accepted);
    }

    /** Every role gets only its own view: the manual, the puzzle, or the tools. */
    @Test
    public void eachRoleGetsOnlyItsOwnView() {
        Random random = new Random(31);
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(random, 3);
            Module.ViewSpec deaf = module.deafView();
            Module.ViewSpec mute = module.muteView();
            Module.ViewSpec blind = module.blindView();

            assertTrue(id + ": the manual must have text for the mute player", !mute.lines.isEmpty());
            assertTrue(id + ": the blind player needs tools", blind.controls > 0);
            assertEquals(id + ": the blind view must not carry colours", 0, blind.chips.size());
            assertTrue(id + ": the blind view must not carry the answer word",
                    blind.word == null || blind.word.isEmpty());
            if (!Module.ID_SWITCHES.equals(id)) {
                assertTrue(id + ": the deaf player must see the puzzle itself", !deaf.chips.isEmpty());
            }
        }
    }

    /** The blind view must say how many wires to draw, since it carries no colours. */
    @Test
    public void everyModuleTellsTheBlindPlayerHowManyControlsToDraw() {
        Random random = new Random(21);
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(random, 3);
            Module.ViewSpec blind = module.blindView();
            assertTrue(id + " must expose controls for the blind player", blind.controls > 0);
        }
        WiresModule wires = new WiresModule();
        wires.generate(random, 3);
        assertEquals(wires.deafView().chips.size(), wires.blindView().controls);
    }

    /** 3 to 6 players: one turn each per stage, and all three roles over three stages. */
    @Test
    public void rolesCoverEveryPlayerAndRotate() {
        for (int players = 3; players <= 6; players++) {
            for (int offset = 0; offset < 3; offset++) {
                Map<Integer, Set<String>> played = new HashMap<>();
                for (int stage = 1; stage <= 3; stage++) {
                    List<Integer> turns = new ArrayList<>();
                    for (String role : Roles.ALL) {
                        for (int i = 0; i < players; i++) {
                            if (role.equals(RoleTeams.roleOf(i, stage, offset))) {
                                turns.add(i);
                            }
                        }
                    }
                    assertEquals(players, turns.size());
                    assertEquals(players, new HashSet<>(turns).size());
                    for (int i = 0; i < players; i++) {
                        played.computeIfAbsent(i, k -> new HashSet<>()).add(RoleTeams.roleOf(i, stage, offset));
                    }
                }
                for (Set<String> roles : played.values()) {
                    assertEquals(3, roles.size());
                }
            }
        }
    }

    private static int colorIndex(String arabicName) {
        if ("أحمر".equals(arabicName)) {
            return 0;
        }
        if ("أزرق".equals(arabicName)) {
            return 1;
        }
        if ("أصفر".equals(arabicName)) {
            return 2;
        }
        return 3;
    }

    private static int[] orderFromManual(Module.ViewSpec spec) {
        for (String line : spec.lines) {
            if (!line.contains("الترتيب المطلوب")) {
                continue;
            }
            String rest = line.substring(line.indexOf(':') + 1).trim();
            String[] parts = rest.split("←");
            int[] order = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                order[i] = Integer.parseInt(parts[i].trim()) - 1;
            }
            return order;
        }
        return new int[0];
    }

    private static int[] columnFor(String glyph) {
        String[] pool = {"▲", "●", "■", "◆", "✚", "★", "✖", "⬟"};
        int[][] columns = {{0, 3, 1, 2}, {2, 0, 3, 1}, {1, 2, 3, 0}, {3, 1, 0, 2}, {2, 3, 0, 1}};
        for (int i = 0; i < pool.length; i++) {
            if (pool[i].equals(glyph)) {
                return columns[i % columns.length];
            }
        }
        return null;
    }
}

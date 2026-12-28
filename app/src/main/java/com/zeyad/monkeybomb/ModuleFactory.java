package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Builds modules by id, and picks the set a stage uses. */
public final class ModuleFactory {

    public static final List<String> ALL = Arrays.asList(
            Module.ID_WIRES, Module.ID_BUTTON, Module.ID_SWITCHES, Module.ID_SYMBOLS, Module.ID_MEMORY,
            Module.ID_COUNTER);

    private ModuleFactory() {
    }

    public static Module create(String id) {
        if (Module.ID_BUTTON.equals(id)) {
            return new BigButtonModule();
        }
        if (Module.ID_SWITCHES.equals(id)) {
            return new SwitchesModule();
        }
        if (Module.ID_SYMBOLS.equals(id)) {
            return new SymbolsModule();
        }
        if (Module.ID_MEMORY.equals(id)) {
            return new MemoryModule();
        }
        if (Module.ID_COUNTER.equals(id)) {
            return new CounterModule();
        }
        return new WiresModule();
    }

    public static List<Module> createAll(List<String> ids) {
        List<Module> modules = new ArrayList<>();
        for (String id : ids) {
            modules.add(create(id));
        }
        return modules;
    }

    public static String arabicName(String id) {
        return create(id).title();
    }
}

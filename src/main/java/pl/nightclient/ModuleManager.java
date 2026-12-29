package pl.nightclient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {}

    public static void registerDefaults() {
        if (!MODULES.isEmpty()) return;

        // Starter entries: these establish the menu and module architecture.
        // Add actual gameplay implementations in their own classes.
        add("FullBright", "Improves visibility in dark areas.", ModuleCategory.RENDER);
        add("HUD", "Client information overlay.", ModuleCategory.RENDER);
        add("Coordinates", "Shows your current coordinates.", ModuleCategory.RENDER);
        add("AutoSprint", "Automatically maintains sprint when possible.", ModuleCategory.MOVEMENT);
        add("InventoryMove", "Allows inventory navigation while moving.", ModuleCategory.PLAYER);
        add("FastPlace", "Client-side placement convenience.", ModuleCategory.WORLD);
        add("ClickGUI", "Opens the NightClient module menu.", ModuleCategory.CLIENT);
    }

    private static void add(String name, String description, ModuleCategory category) {
        MODULES.add(new Module(name, description, category));
    }

    public static List<Module> getModules() {
        return Collections.unmodifiableList(MODULES);
    }
}

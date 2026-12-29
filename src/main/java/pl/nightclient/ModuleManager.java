package pl.nightclient;

import net.minecraft.client.MinecraftClient;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static double previousGamma = -1.0;
    private static boolean autoWalkApplied;
    private static boolean savedForwardPressed;

    private ModuleManager() {}

    public static void registerDefaults() {
        if (!MODULES.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();

        // Implemented modules
        add("FullBright", "Raises gamma while enabled.", ModuleCategory.RENDER, true, enabled -> {
            if (client.options == null) return;
            if (enabled) {
                previousGamma = client.options.getGamma().getValue();
                client.options.getGamma().setValue(16.0);
            } else if (previousGamma >= 0.0) {
                client.options.getGamma().setValue(previousGamma);
                previousGamma = -1.0;
            }
        });
        add("Coordinates", "Displays your XYZ coordinates on the HUD.", ModuleCategory.RENDER, true, null);
        add("FPS", "Displays the current frame rate on the HUD.", ModuleCategory.RENDER, true, null);
        add("ModuleList", "Displays enabled NightClient modules on the HUD.", ModuleCategory.RENDER, true, null);
        add("AutoSprint", "Sprints while moving forward when allowed.", ModuleCategory.MOVEMENT, true, null);
        add("AutoWalk", "Keeps the forward movement key pressed.", ModuleCategory.MOVEMENT, true, null);
        add("AutoJump", "Automatically jumps while moving on the ground.", ModuleCategory.MOVEMENT, true, null);
        add("AutoRespawn", "Requests respawn automatically after death.", ModuleCategory.PLAYER, true, null);

        // Planned module entries. These are visible in the GUI but intentionally not toggleable yet.
        planned("KillAura", "Automatic combat targeting.", ModuleCategory.COMBAT);
        planned("AimAssist", "Assisted target aiming.", ModuleCategory.COMBAT);
        planned("Criticals", "Critical-hit utility.", ModuleCategory.COMBAT);
        planned("AutoWeapon", "Selects a preferred weapon.", ModuleCategory.COMBAT);
        planned("AutoTotem", "Totem inventory helper.", ModuleCategory.COMBAT);
        planned("AutoArmor", "Automatic armor management.", ModuleCategory.COMBAT);
        planned("AntiKnockback", "Knockback handling option.", ModuleCategory.COMBAT);
        planned("ShieldBreaker", "Shield combat helper.", ModuleCategory.COMBAT);

        planned("Speed", "Movement speed mode.", ModuleCategory.MOVEMENT);
        planned("Fly", "Flight mode.", ModuleCategory.MOVEMENT);
        planned("NoFall", "Fall-damage prevention mode.", ModuleCategory.MOVEMENT);
        planned("Step", "Step-height movement option.", ModuleCategory.MOVEMENT);
        planned("Jesus", "Liquid-surface movement mode.", ModuleCategory.MOVEMENT);
        planned("Spider", "Wall-climbing movement mode.", ModuleCategory.MOVEMENT);
        planned("Dolphin", "Water movement helper.", ModuleCategory.MOVEMENT);
        planned("SafeWalk", "Edge-walking assistance.", ModuleCategory.MOVEMENT);
        planned("ToggleSneak", "Toggle-sneak option.", ModuleCategory.MOVEMENT);

        planned("ESP", "Highlights selected entities.", ModuleCategory.RENDER);
        planned("PlayerESP", "Highlights players.", ModuleCategory.RENDER);
        planned("MobESP", "Highlights mobs.", ModuleCategory.RENDER);
        planned("ItemESP", "Highlights dropped items.", ModuleCategory.RENDER);
        planned("Tracers", "Draws lines to selected entities.", ModuleCategory.RENDER);
        planned("Nametags", "Enhanced entity name labels.", ModuleCategory.RENDER);
        planned("XRay", "World block visibility mode.", ModuleCategory.RENDER);
        planned("StorageESP", "Highlights storage blocks.", ModuleCategory.RENDER);
        planned("Search", "Highlights configured blocks and items.", ModuleCategory.RENDER);

        planned("AutoEat", "Automatically manages eating.", ModuleCategory.PLAYER);
        planned("AutoTool", "Selects a suitable tool.", ModuleCategory.PLAYER);
        planned("AutoFish", "Fishing automation.", ModuleCategory.PLAYER);
        planned("FastPlace", "Faster block placement option.", ModuleCategory.PLAYER);
        planned("FastBreak", "Faster block breaking option.", ModuleCategory.PLAYER);
        planned("InventoryMove", "Movement while inventory screens are open.", ModuleCategory.PLAYER);
        planned("AutoReconnect", "Reconnect helper.", ModuleCategory.PLAYER);

        planned("Nuker", "Area block-breaking utility.", ModuleCategory.WORLD);
        planned("Scaffold", "Assisted block placement.", ModuleCategory.WORLD);
        planned("Excavator", "Area excavation utility.", ModuleCategory.WORLD);
        planned("AutoBuild", "Build-template helper.", ModuleCategory.WORLD);
        planned("LiquidInteract", "Liquid interaction option.", ModuleCategory.WORLD);
        planned("Timer", "Client tick-rate option.", ModuleCategory.WORLD);

        planned("Freecam", "Detached camera mode.", ModuleCategory.MISC);
        planned("AutoGG", "Post-game chat message helper.", ModuleCategory.MISC);
        planned("AntiAFK", "Idle activity helper.", ModuleCategory.MISC);
        planned("ChatTweaks", "Chat display enhancements.", ModuleCategory.MISC);
        planned("Notifications", "Client event notifications.", ModuleCategory.MISC);
        planned("BetterChat", "Chat interface enhancements.", ModuleCategory.MISC);
        planned("DiscordRPC", "Discord Rich Presence integration.", ModuleCategory.MISC);

        planned("ConfigManager", "Save and load client configurations.", ModuleCategory.CLIENT);
        planned("Keybinds", "Manage module key bindings.", ModuleCategory.CLIENT);
        planned("Themes", "Change client colors and appearance.", ModuleCategory.CLIENT);
    }

    private static void add(String name, String description, ModuleCategory category,
                            boolean implemented, Consumer<Boolean> action) {
        MODULES.add(new Module(name, description, category, implemented, action));
    }

    private static void planned(String name, String description, ModuleCategory category) {
        add(name, description, category, false, null);
    }

    public static void tick(MinecraftClient client) {
        if (client.options == null) return;

        Module autoWalk = get("AutoWalk");
        boolean walkEnabled = autoWalk != null && autoWalk.isEnabled()
                && client.player != null && client.world != null;
        if (walkEnabled && !autoWalkApplied) {
            savedForwardPressed = client.options.forwardKey.isPressed();
            autoWalkApplied = true;
        }
        if (walkEnabled) {
            client.options.forwardKey.setPressed(true);
        } else if (autoWalkApplied) {
            client.options.forwardKey.setPressed(savedForwardPressed);
            autoWalkApplied = false;
        }

        if (client.player == null || client.world == null) return;

        Module autoJump = get("AutoJump");
        if (autoJump != null && autoJump.isEnabled()
                && client.options.forwardKey.isPressed() && client.player.isOnGround()
                && !client.player.isTouchingWater() && !client.player.isInLava()) {
            client.player.jump();
        }

        Module autoRespawn = get("AutoRespawn");
        if (autoRespawn != null && autoRespawn.isEnabled() && client.player.isDead()) {
            client.player.requestRespawn();
        }

        Module sprint = get("AutoSprint");
        if (sprint != null && sprint.isEnabled()) {
            boolean movingForward = client.options.forwardKey.isPressed();
            boolean canSprint = movingForward && !client.player.isSneaking()
                    && !client.player.horizontalCollision;
            client.player.setSprinting(canSprint);
        }
    }

    public static Module get(String name) {
        for (Module module : MODULES) {
            if (module.getName().equalsIgnoreCase(name)) return module;
        }
        return null;
    }

    public static boolean isEnabled(String name) {
        Module module = get(name);
        return module != null && module.isEnabled();
    }

    public static List<Module> getModules() {
        return Collections.unmodifiableList(MODULES);
    }
}

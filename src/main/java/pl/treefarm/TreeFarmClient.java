package pl.treefarm;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

public class TreeFarmClient implements ClientModInitializer {
    public enum PickMode { NONE, CHEST, DISPENSER, TRIGGER }

    public static final TreeFarmBot BOT = new TreeFarmBot();
    public static PickMode pickMode = PickMode.NONE;

    private static KeyBinding openKey;
    private static KeyBinding toggleKey;
    private static boolean suppressOffhand = false;

    @Override
    public void onInitializeClient() {
        TreeFarmConfig.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.treefarm.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.treefarm"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.treefarm.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.treefarm"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            suppressOffhand = false;

            while (openKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new TreeFarmScreen());
                }
            }
            while (toggleKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    BOT.toggle(client);
                }
            }
            BOT.tick(client);
        });

        // Tryb wybierania: PPM na blok zapisuje jego pozycje (i anuluje klikniecie)
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.isClient() || pickMode == PickMode.NONE) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND) {
                return suppressOffhand ? ActionResult.FAIL : ActionResult.PASS;
            }

            BlockPos pos = hit.getBlockPos();
            TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
            String name;
            switch (pickMode) {
                case CHEST -> { cfg.chest = TreeFarmConfig.fromPos(pos); name = "Skrzynka"; }
                case DISPENSER -> { cfg.dispenser = TreeFarmConfig.fromPos(pos); name = "Dispenser"; }
                case TRIGGER -> { cfg.trigger = TreeFarmConfig.fromPos(pos); name = "Przycisk/dźwignia"; }
                default -> { return ActionResult.PASS; }
            }
            cfg.save();
            pickMode = PickMode.NONE;
            suppressOffhand = true;
            player.sendMessage(Text.literal("§a[TreeFarm] " + name + " ustawione: "
                    + pos.getX() + " " + pos.getY() + " " + pos.getZ() + "  (J = menu)"), false);
            return ActionResult.FAIL;
        });
    }
}

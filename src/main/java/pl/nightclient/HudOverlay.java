package pl.nightclient;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

public final class HudOverlay {
    private HudOverlay() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.of("nightclient", "client_hud"),
                (context, tickCounter) -> {
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client.player == null || client.world == null) return;

                    int y = 8;
                    if (ModuleManager.isEnabled("Coordinates")) {
                        String coords = String.format("XYZ  %.1f  %.1f  %.1f",
                                client.player.getX(), client.player.getY(), client.player.getZ());
                        context.fill(7, y - 3, 150, y + 11, 0x990D0D14);
                        context.drawText(client.textRenderer, coords, 11, y, 0xFFFFFFFF, true);
                        y += 17;
                    }

                    if (ModuleManager.isEnabled("FPS")) {
                        String fps = "FPS  " + client.getCurrentFps();
                        context.fill(7, y - 3, 95, y + 11, 0x990D0D14);
                        context.drawText(client.textRenderer, fps, 11, y, 0xFFFFFFFF, true);
                    }

                    if (ModuleManager.isEnabled("ModuleList")) {
                        int right = context.getScaledWindowWidth() - 8;
                        int listY = 8;
                        for (Module module : ModuleManager.getModules()) {
                            if (!module.isEnabled()) continue;
                            String label = module.getName();
                            int textWidth = client.textRenderer.getWidth(label);
                            context.fill(right - textWidth - 10, listY - 3,
                                    right + 2, listY + 11, 0x990D0D14);
                            context.drawText(client.textRenderer, label,
                                    right - textWidth - 5, listY, 0xFFFF646E, true);
                            listY += 15;
                        }
                    }
                });
    }
}

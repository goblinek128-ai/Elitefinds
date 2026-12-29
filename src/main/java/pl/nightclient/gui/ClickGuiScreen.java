
package pl.nightclient.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.nightclient.Module;
import pl.nightclient.ModuleManager;

import java.util.List;

public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 250;
    private static final int ROW_HEIGHT = 24;
    private int scroll;

    public ClickGuiScreen() {
        super(Text.literal("NightClient"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int left = (width - PANEL_WIDTH) / 2;
        int top = Math.max(24, (height - 300) / 2);

        context.fill(left, top, left + PANEL_WIDTH, top + 34, 0xEE17171D);
        context.drawText(textRenderer, "NIGHTCLIENT",
                left + 12, top + 12, 0xFFFF5555, false);

        context.fill(left, top + 34, left + PANEL_WIDTH,
                top + 300, 0xDD24242C);

        List<Module> modules = ModuleManager.getModules();
        int y = top + 44 - scroll;

        for (Module module : modules) {
            if (y >= top + 38 && y + 20 <= top + 296) {
                int color = module.isEnabled()
                        ? 0xFFB83B45 : 0xFF383842;

                context.fill(left + 8, y,
                        left + PANEL_WIDTH - 8, y + 20, color);

                context.drawText(textRenderer, module.getName(),
                        left + 16, y + 6, 0xFFFFFFFF, false);

                context.drawText(textRenderer,
                        module.isEnabled() ? "ON" : "OFF",
                        left + PANEL_WIDTH - 34, y + 6,
                        0xFFFFFFFF, false);
            }
            y += ROW_HEIGHT;
        }

        context.drawText(textRenderer,
                "Right Shift: close | Click: toggle",
                left - 65, top + 310, 0xFFCCCCCC, false);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(
            net.minecraft.client.gui.Click click,
            boolean doubled
    ) {
        if (click.button() == 0) {
            double mouseX = click.x();
            double mouseY = click.y();

            int left = (width - PANEL_WIDTH) / 2;
            int top = Math.max(24, (height - 300) / 2);
            int y = top + 44 - scroll;

            for (Module module : ModuleManager.getModules()) {
                if (mouseX >= left + 8
                        && mouseX <= left + PANEL_WIDTH - 8
                        && mouseY >= y
                        && mouseY <= y + 20) {
                    module.toggle();
                    return true;
                }
                y += ROW_HEIGHT;
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

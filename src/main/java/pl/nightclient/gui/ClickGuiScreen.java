package pl.nightclient.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import pl.nightclient.Module;
import pl.nightclient.ModuleCategory;
import pl.nightclient.ModuleManager;

import java.util.ArrayList;
import java.util.List;

public final class ClickGuiScreen extends Screen {
    private static final int PANEL_W = 520;
    private static final int PANEL_H = 330;
    private static final int SIDEBAR_W = 132;
    private static final int ROW_H = 34;
    private ModuleCategory selected = ModuleCategory.RENDER;
    private int scroll;

    public ClickGuiScreen() {
        super(Text.literal("NightClient"));
    }

    private int left() { return (width - PANEL_W) / 2; }
    private int top() { return (height - PANEL_H) / 2; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x99060910);

        int x = left();
        int y = top();

        // Main frame and header
        ctx.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF0181922);
        ctx.fill(x, y, x + PANEL_W, y + 46, 0xFF11121A);
        ctx.fill(x, y + 45, x + PANEL_W, y + 47, 0xFFE04B58);
        ctx.drawText(textRenderer, "NIGHTCLIENT", x + 18, y + 12, 0xFFFF6670, false);
        ctx.drawText(textRenderer, "1.21.11  /  FABRIC", x + PANEL_W - 112, y + 15,
                0xFF9A9AA8, false);

        // Sidebar
        ctx.fill(x, y + 47, x + SIDEBAR_W, y + PANEL_H, 0xFF13141D);
        ctx.drawText(textRenderer, "CATEGORIES", x + 15, y + 61, 0xFF777987, false);

        ModuleCategory[] categories = ModuleCategory.values();
        int cy = y + 84;
        for (ModuleCategory category : categories) {
            boolean active = selected == category;
            if (active) {
                ctx.fill(x + 8, cy - 5, x + SIDEBAR_W - 8, cy + 20, 0xFF71323C);
                ctx.fill(x + 8, cy - 5, x + 11, cy + 20, 0xFFFF6670);
            }
            String label = title(category);
            ctx.drawText(textRenderer, label, x + 19, cy + 2,
                    active ? 0xFFFFFFFF : 0xFFB4B5C0, false);
            cy += 31;
        }

        // Module list
        int contentX = x + SIDEBAR_W + 18;
        int contentRight = x + PANEL_W - 18;
        ctx.drawText(textRenderer, title(selected), contentX, y + 62, 0xFFFFFFFF, false);
        ctx.drawText(textRenderer, "Click a module to enable or disable it",
                contentX, y + 78, 0xFF888A98, false);

        List<Module> modules = modulesFor(selected);
        int rowY = y + 105 - scroll;
        if (modules.isEmpty()) {
            ctx.drawText(textRenderer, "No implemented modules in this category yet.",
                    contentX + 4, rowY + 8, 0xFF9A9BA7, false);
        }
        for (Module module : modules) {
            if (rowY + ROW_H > y + 98 && rowY < y + PANEL_H - 12) {
                boolean enabled = module.isEnabled();
                boolean implemented = module.isImplemented();
                ctx.fill(contentX, rowY, contentRight, rowY + 29,
                        enabled ? 0xFF3B252D : 0xFF252630);
                ctx.fill(contentRight - 76, rowY + 6, contentRight - 8, rowY + 23,
                        implemented ? (enabled ? 0xFFB83F4B : 0xFF41424D) : 0xFF30313A);
                ctx.drawText(textRenderer, module.getName(), contentX + 10, rowY + 5,
                        0xFFF4F4F7, false);
                String state = implemented ? (enabled ? "ON" : "OFF") : "PLANNED";
                int stateWidth = textRenderer.getWidth(state);
                ctx.drawText(textRenderer, state,
                        contentRight - 14 - stateWidth, rowY + 11,
                        implemented ? 0xFFFFFFFF : 0xFFB7B8C2, false);
                ctx.drawText(textRenderer, module.getDescription(),
                        contentX + 10, rowY + 17, 0xFF9A9BA7, false);
            }
            rowY += ROW_H;
        }

        ctx.drawText(textRenderer, "RIGHT SHIFT  •  CLOSE MENU",
                x + 17, y + PANEL_H - 18, 0xFF777987, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private List<Module> modulesFor(ModuleCategory category) {
        List<Module> result = new ArrayList<>();
        for (Module module : ModuleManager.getModules()) {
            if (module.getCategory() == category) result.add(module);
        }
        return result;
    }

    private String title(ModuleCategory category) {
        String raw = category.name().toLowerCase();
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);

        double mx = click.x();
        double my = click.y();
        int x = left();
        int y = top();

        // Category selection
        int cy = y + 79;
        for (ModuleCategory category : ModuleCategory.values()) {
            if (mx >= x + 8 && mx <= x + SIDEBAR_W - 8
                    && my >= cy - 5 && my <= cy + 20) {
                selected = category;
                scroll = 0;
                return true;
            }
            cy += 31;
        }

        // Module toggles
        int contentX = x + SIDEBAR_W + 18;
        int contentRight = x + PANEL_W - 18;
        int rowY = y + 105 - scroll;
        for (Module module : modulesFor(selected)) {
            if (mx >= contentX && mx <= contentRight
                    && my >= rowY && my <= rowY + 29) {
                if (module.isImplemented()) {
                    module.toggle();
                }
                return true;
            }
            rowY += ROW_H;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        int count = modulesFor(selected).size();
        int maxScroll = Math.max(0, count * ROW_H - 200);
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - verticalAmount * ROW_H));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

package pl.nightclient.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.nightclient.Module;
import pl.nightclient.ModuleCategory;
import pl.nightclient.ModuleManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ClickGuiScreen extends Screen {
    private static final int PANEL_W = 650;
    private static final int PANEL_H = 410;
    private static final int SIDEBAR_W = 150;
    private static final int CARD_W = 220;
    private static final int CARD_H = 58;
    private static final int CARD_GAP_X = 12;
    private static final int CARD_GAP_Y = 10;

    private ModuleCategory selected = ModuleCategory.RENDER;
    private int scroll;
    private TextFieldWidget searchField;

    public ClickGuiScreen() {
        super(Text.literal("NightClient"));
    }

    private int left() { return (width - PANEL_W) / 2; }
    private int top() { return (height - PANEL_H) / 2; }
    private String query() {
        return searchField == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void init() {
        super.init();
        int x = left();
        int y = top();
        searchField = new TextFieldWidget(textRenderer, x + SIDEBAR_W + 18, y + 57, 275, 22,
                Text.literal("Search modules"));
        searchField.setMaxLength(48);
        searchField.setPlaceholder(Text.literal("Search modules..."));
        searchField.setDrawsBackground(false);
        searchField.setEditableColor(0xFFE7E8ED);
        searchField.setUneditableColor(0xFF888A98);
        searchField.setChangedListener(value -> scroll = 0);
        addDrawableChild(searchField);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xB9000000);
        int x = left(), y = top();
        ctx.fill(x + 4, y + 5, x + PANEL_W + 4, y + PANEL_H + 5, 0x55000000);
        ctx.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF014151D);
        ctx.fill(x, y, x + PANEL_W, y + 48, 0xFF101118);
        ctx.fill(x, y + 47, x + PANEL_W, y + 49, 0xFFE34B5B);

        // Brand header
        ctx.fill(x + 17, y + 13, x + 36, y + 32, 0xFFE34B5B);
        ctx.drawText(textRenderer, "N", x + 22, y + 18, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "NIGHTCLIENT", x + 45, y + 12, 0xFFF4F4F7, true);
        ctx.drawText(textRenderer, "FABRIC CLIENT  /  1.21.11", x + 45, y + 27, 0xFF858795, false);
        ctx.drawText(textRenderer, "RIGHT SHIFT  •  CLOSE", x + PANEL_W - 150, y + 19, 0xFF8F909D, false);

        // Sidebar
        ctx.fill(x, y + 49, x + SIDEBAR_W, y + PANEL_H, 0xFF11121A);
        ctx.drawText(textRenderer, "WORKSPACE", x + 16, y + 66, 0xFF777987, false);
        int cy = y + 88;
        for (ModuleCategory category : ModuleCategory.values()) {
            boolean active = selected == category && query().isEmpty();
            if (active) {
                ctx.fill(x + 8, cy - 5, x + SIDEBAR_W - 9, cy + 22, 0xFF3B2029);
                ctx.fill(x + 8, cy - 5, x + 11, cy + 22, 0xFFFF5B6A);
            }
            ctx.drawText(textRenderer, categoryLabel(category), x + 19, cy + 3,
                    active ? 0xFFFFFFFF : 0xFFB4B5C0, false);
            int count = countFor(category);
            String n = Integer.toString(count);
            ctx.drawText(textRenderer, n, x + SIDEBAR_W - 22 - textRenderer.getWidth(n),
                    cy + 3, 0xFF777987, false);
            cy += 34;
        }
        ctx.fill(x + 14, y + PANEL_H - 42, x + SIDEBAR_W - 14, y + PANEL_H - 41, 0xFF30313A);
        ctx.drawText(textRenderer, "NIGHTCLIENT", x + 16, y + PANEL_H - 31, 0xFF777987, false);
        ctx.drawText(textRenderer, "LOCAL BUILD", x + 16, y + PANEL_H - 18, 0xFF555763, false);

        // Main content
        int contentX = x + SIDEBAR_W + 18;
        int contentRight = x + PANEL_W - 18;
        // Search field
        ctx.fill(contentX - 1, y + 57, contentX + 280, y + 84, 0xFF22232D);
        ctx.fill(contentX - 1, y + 57, contentX + 280, y + 58, 0xFF383944);
        ctx.drawText(textRenderer, "⌕", contentX + 7, y + 65, 0xFF8F909D, false);
        ctx.drawText(textRenderer, "×", contentX + 264, y + 64, 0xFF8F909D, false);
        if (searchField != null) {
            searchField.setX(contentX + 23);
            searchField.setY(y + 63);
            searchField.setWidth(234);
        }

        ctx.drawText(textRenderer, query().isEmpty() ? categoryLabel(selected) : "Search results",
                contentX, y + 96, 0xFFF2F2F5, true);
        ctx.drawText(textRenderer, query().isEmpty()
                        ? implementedCount() + " active modules  /  " + ModuleManager.getModules().size() + " total"
                        : "Matching modules across all categories",
                contentX, y + 113, 0xFF858795, false);

        List<Module> modules = filteredModules();
        int startY = y + 140 - scroll;
        int colGap = CARD_GAP_X;
        int col2 = contentX + CARD_W + colGap;
        int visibleBottom = y + PANEL_H - 14;
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = col == 0 ? contentX : col2;
            int cyCard = startY + row * (CARD_H + CARD_GAP_Y);
            if (cyCard + CARD_H < y + 96 || cyCard > visibleBottom) continue;

            boolean enabled = module.isEnabled();
            boolean implemented = module.isImplemented();
            boolean hovered = mouseX >= cx && mouseX <= cx + CARD_W
                    && mouseY >= cyCard && mouseY <= cyCard + CARD_H;
            int bg = enabled ? 0xFF2C2029 : (hovered ? 0xFF292A35 : 0xFF20212A);
            ctx.fill(cx, cyCard, cx + CARD_W, cyCard + CARD_H, bg);
            ctx.fill(cx, cyCard, cx + 2, cyCard + CARD_H,
                    enabled ? 0xFFFF596A : 0xFF383944);
            ctx.drawText(textRenderer, module.getName(), cx + 11, cyCard + 9,
                    0xFFF2F2F5, true);
            String desc = module.getDescription();
            if (textRenderer.getWidth(desc) > CARD_W - 22) {
                while (!desc.isEmpty() && textRenderer.getWidth(desc + "...") > CARD_W - 22)
                    desc = desc.substring(0, desc.length() - 1);
                desc += "...";
            }
            ctx.drawText(textRenderer, desc, cx + 11, cyCard + 27, 0xFF9294A1, false);

            int sx = cx + CARD_W - 54, sy = cyCard + 18;
            if (implemented) {
                ctx.fill(sx, sy, sx + 42, sy + 21, enabled ? 0xFFB93F50 : 0xFF41424D);
                ctx.fill(enabled ? sx + 23 : sx + 3, sy + 3,
                        enabled ? sx + 39 : sx + 19, sy + 18, 0xFFF4F4F7);
                ctx.drawText(textRenderer, enabled ? "ON" : "OFF",
                        sx - 1, sy - 12, enabled ? 0xFFFF8C98 : 0xFF777987, false);
            } else {
                ctx.drawText(textRenderer, "PLANNED", sx - 3, sy + 6, 0xFF777987, false);
            }
        }

        if (modules.isEmpty()) {
            ctx.drawText(textRenderer, "No modules found", contentX + 8, y + 125, 0xFFB4B5C0, false);
            ctx.drawText(textRenderer, "Try another name or description.", contentX + 8, y + 142,
                    0xFF777987, false);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    private List<Module> filteredModules() {
        List<Module> result = new ArrayList<>();
        String q = query();
        for (Module module : ModuleManager.getModules()) {
            if (q.isEmpty()) {
                if (module.getCategory() == selected) result.add(module);
            } else if (module.getName().toLowerCase(Locale.ROOT).contains(q)
                    || module.getDescription().toLowerCase(Locale.ROOT).contains(q)
                    || categoryLabel(module.getCategory()).toLowerCase(Locale.ROOT).contains(q)) {
                result.add(module);
            }
        }
        return result;
    }

    private int implementedCount() {
        int count = 0;
        for (Module module : ModuleManager.getModules()) if (module.isImplemented()) count++;
        return count;
    }

    private int countFor(ModuleCategory category) {
        int count = 0;
        for (Module m : ModuleManager.getModules()) if (m.getCategory() == category) count++;
        return count;
    }

    private String categoryLabel(ModuleCategory category) {
        String raw = category.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        if (click.button() != 0) return false;
        double mx = click.x(), my = click.y();
        int x = left(), y = top();

        if (query().isEmpty()) {
            int cy = y + 83;
            for (ModuleCategory category : ModuleCategory.values()) {
                if (mx >= x + 8 && mx <= x + SIDEBAR_W - 9
                        && my >= cy - 5 && my <= cy + 22) {
                    selected = category;
                    scroll = 0;
                    return true;
                }
                cy += 34;
            }
        }

        int contentX = x + SIDEBAR_W + 18;
        int col2 = contentX + CARD_W + CARD_GAP_X;
        List<Module> modules = filteredModules();
        if (mx >= contentX + 258 && mx <= contentX + 280
                && my >= y + 57 && my <= y + 84 && searchField != null) {
            searchField.setText("");
            scroll = 0;
            return true;
        }

        int startY = y + 140 - scroll;
        for (int i = 0; i < modules.size(); i++) {
            int cx = (i % 2 == 0) ? contentX : col2;
            int cyCard = startY + (i / 2) * (CARD_H + CARD_GAP_Y);
            if (mx >= cx && mx <= cx + CARD_W && my >= cyCard && my <= cyCard + CARD_H) {
                Module module = modules.get(i);
                if (module.isImplemented()) module.toggle();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        int rows = (filteredModules().size() + 1) / 2;
        int maxScroll = Math.max(0, rows * (CARD_H + CARD_GAP_Y) - 225);
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - verticalAmount * 34));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

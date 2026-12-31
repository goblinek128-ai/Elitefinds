package pl.treefarm;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class TreeFarmScreen extends Screen {
    private ButtonWidget chestBtn, dispBtn, trigBtn, plantBtn, chopBtn, runBtn;

    public TreeFarmScreen() {
        super(Text.literal("TreeFarm"));
    }

    private Text chestLabel() {
        return Text.literal("Skrzynka (SKĄD brać): " + TreeFarmConfig.fmt(TreeFarmConfig.INSTANCE.chest));
    }

    private Text dispLabel() {
        return Text.literal("Dispenser (GDZIE dać bone meal): " + TreeFarmConfig.fmt(TreeFarmConfig.INSTANCE.dispenser));
    }

    private Text trigLabel() {
        return Text.literal("Przycisk/dźwignia (opcj.): " + TreeFarmConfig.fmt(TreeFarmConfig.INSTANCE.trigger));
    }

    private Text plantLabel() {
        return Text.literal("Sadzenie sadzonek: " + (TreeFarmConfig.INSTANCE.plant ? "TAK" : "NIE"));
    }

    private Text chopLabel() {
        return Text.literal("Rąbanie drewna: " + (TreeFarmConfig.INSTANCE.chop ? "TAK" : "NIE"));
    }

    private Text runLabel() {
        return Text.literal(TreeFarmClient.BOT.isRunning() ? "§cSTOP" : "§aSTART");
    }

    @Override
    protected void init() {
        TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
        int left = this.width / 2 - 140;
        int y = Math.max(30, this.height / 2 - 85);

        chestBtn = addDrawableChild(ButtonWidget.builder(chestLabel(),
                b -> startPick(TreeFarmClient.PickMode.CHEST, "SKRZYNKĘ (źródło bone meala)"))
                .dimensions(left, y, 256, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
            cfg.chest = null; cfg.save(); chestBtn.setMessage(chestLabel());
        }).dimensions(left + 260, y, 20, 20).build());

        y += 24;
        dispBtn = addDrawableChild(ButtonWidget.builder(dispLabel(),
                b -> startPick(TreeFarmClient.PickMode.DISPENSER, "DISPENSER (cel bone meala)"))
                .dimensions(left, y, 256, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
            cfg.dispenser = null; cfg.save(); dispBtn.setMessage(dispLabel());
        }).dimensions(left + 260, y, 20, 20).build());

        y += 24;
        trigBtn = addDrawableChild(ButtonWidget.builder(trigLabel(),
                b -> startPick(TreeFarmClient.PickMode.TRIGGER, "PRZYCISK lub DŹWIGNIĘ podpiętą do dispensera"))
                .dimensions(left, y, 256, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
            cfg.trigger = null; cfg.save(); trigBtn.setMessage(trigLabel());
        }).dimensions(left + 260, y, 20, 20).build());

        y += 30;
        plantBtn = addDrawableChild(ButtonWidget.builder(plantLabel(), b -> {
            cfg.plant = !cfg.plant; cfg.save(); plantBtn.setMessage(plantLabel());
        }).dimensions(left, y, 138, 20).build());
        chopBtn = addDrawableChild(ButtonWidget.builder(chopLabel(), b -> {
            cfg.chop = !cfg.chop; cfg.save(); chopBtn.setMessage(chopLabel());
        }).dimensions(left + 142, y, 138, 20).build());

        y += 30;
        runBtn = addDrawableChild(ButtonWidget.builder(runLabel(), b -> {
            TreeFarmClient.BOT.toggle(this.client);
            this.close();
        }).dimensions(left, y, 138, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Zamknij"), b -> this.close())
                .dimensions(left + 142, y, 138, 20).build());
    }

    private void startPick(TreeFarmClient.PickMode mode, String what) {
        TreeFarmClient.pickMode = mode;
        TreeFarmClient.BOT.stop(this.client, null);
        this.close();
        if (this.client.player != null) {
            this.client.player.sendMessage(Text.literal("§e[TreeFarm] Kliknij PRAWYM przyciskiem na " + what + "."), false);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int top = Math.max(30, this.height / 2 - 85);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("TreeFarm - auto sadzenie i rąbanie"), cx, top - 18, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Kliknij przycisk, potem PPM na blok w świecie."), cx, top + 152, 0xFFAAAAAA);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Sadzonka rośnie w bloku PRZED dispenserem. K = start/stop."), cx, top + 164, 0xFFAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

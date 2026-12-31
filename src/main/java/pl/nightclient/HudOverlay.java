import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

HudRenderCallback.EVENT.register((DrawContext ctx, RenderTickCounter tickCounter) -> {
    // tutaj ten sam kod rysowania, co w obecnym lambdzie
});

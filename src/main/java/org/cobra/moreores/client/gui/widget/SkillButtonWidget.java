package org.cobra.moreores.client.gui.widget;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.util.Identifier;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.networking.OpenSkillTreePayload;

public final class SkillButtonWidget extends ButtonWidget {

    private static final Identifier TEXTURE =
            MoreOresModInitializer.id("textures/gui/container/button/skill.png");
    private static final Identifier HIGHLIGHTED_TEXTURE =
            MoreOresModInitializer.id("textures/gui/container/button/skill_highlighted.png");

    private SkillButtonWidget(int x, int y) {
        super(
                x,
                y,
                16,
                16,
                net.minecraft.text.Text.translatable("key.talents"),
                button -> ClientPlayNetworking.send(new OpenSkillTreePayload()),
                DEFAULT_NARRATION_SUPPLIER
        );
    }

    public static SkillButtonWidget create(int x, int y) {
        return new SkillButtonWidget(x, y);
    }

    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
        Identifier texture = isHovered() ? HIGHLIGHTED_TEXTURE : TEXTURE;

        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                texture,
                getX(),
                getY(),
                0.0F,
                0.0F,
                getWidth(),
                getHeight(),
                16,
                16
        );

        if (isHovered()) {
            context.drawTooltip(getMessage(), mouseX, mouseY);
        }
    }
}

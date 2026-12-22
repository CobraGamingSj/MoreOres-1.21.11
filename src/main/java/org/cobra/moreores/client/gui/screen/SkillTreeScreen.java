package org.cobra.moreores.client.gui.screen;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.client.gui.SkillHolderSlot;

import java.util.ArrayList;
import java.util.List;

public class SkillTreeScreen extends HandledScreen<SkillTreeScreenHandler> {

    private static final Identifier WINDOW =
            MoreOresModInitializer.id("textures/gui/skill_tree/window.png");
    private static final Identifier INNER =
            MoreOresModInitializer.id("textures/gui/sprites/inner_window.png");
    private static final Identifier VIGNETTE =
            MoreOresModInitializer.id("textures/gui/sprites/vignette.png");
    private static final Identifier TOP =
            MoreOresModInitializer.id("textures/gui/sprites/connector_top_active.png");
    private static final Identifier BOTTOM =
            MoreOresModInitializer.id("textures/gui/sprites/connector_bottom_active.png");
    private static final Identifier SIDE =
            MoreOresModInitializer.id("textures/gui/sprites/connector_side_active.png");

    public SkillTreeScreen(
            SkillTreeScreenHandler handler,
            PlayerInventory inventory,
            Text title
    ) {
        super(handler, inventory, title);

        this.backgroundWidth = 256;
        this.backgroundHeight = 226;
        this.playerInventoryTitleY = 1000;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;

        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                WINDOW,
                x,
                y,
                0,
                0,
                backgroundWidth,
                backgroundHeight,
                256,
                256
        );
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                INNER,
                x + 12,
                y + 21,
                0,
                0,
                232,
                100,
                256,
                256
        );
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                VIGNETTE,
                x + 12,
                y + 21,
                0,
                0,
                232,
                100,
                256,
                256
        );

        for (Slot slot : handler.slots) {
            if (!(slot instanceof SkillHolderSlot) || slot.getStack().isEmpty()) {
                continue;
            }

            switch (slot.getIndex()) {
                case 0 -> {
                    drawSprite(context, TOP, 25, 34);
                    drawSprite(context, BOTTOM, 25, 80);
                }
                case 1 -> drawSprite(context, SIDE, 68, 29);
                case 2 -> drawSprite(context, SIDE, 68, 85);
                case 3 -> drawSprite(context, SIDE, 108, 29);
                case 4 -> drawSprite(context, SIDE, 108, 85);
                case 5 -> drawSprite(context, SIDE, 148, 29);
                case 6 -> drawSprite(context, SIDE, 148, 85);
                case 7 -> drawSprite(context, SIDE, 188, 29);
                case 8 -> drawSprite(context, SIDE, 188, 85);
            }
        }
    }

    private void drawSprite(DrawContext context, Identifier texture, int dx, int dy) {
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x + dx,
                y + dy,
                0,
                0,
                28,
                28,
                28,
                28
        );
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        SkillHolderSlot hovered = null;

        for (Slot slot : handler.slots) {
            if (slot instanceof SkillHolderSlot skillSlot
                    && isPointWithinBounds(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                hovered = skillSlot;
                break;
            }
        }

        if (hovered == null) {
            return;
        }

        long remainingMillis = Math.max(
                0L,
                handler.getExpiresAt(hovered.getSkillIndex()) - System.currentTimeMillis()
        );
        long secondsRemaining = remainingMillis / 1000;
        long hours = secondsRemaining / 3600;
        long minutes = secondsRemaining % 3600 / 60;
        long seconds = secondsRemaining % 60;

        String time = hours > 0
                ? String.format("%dh %02dm %02ds", hours, minutes, seconds)
                : String.format("%dm %02ds", minutes, seconds);

        List<Text> tooltip = new ArrayList<>();
        tooltip.add(
                Text.literal(formatSkillName(hovered.getSkill().skillId().getPath()))
                        .formatted(Formatting.RED)
        );
        tooltip.add(Text.empty());
        tooltip.add(Text.literal("When unlocked:").formatted(Formatting.GRAY));
        tooltip.add(
                Text.literal(" ")
                        .append(hovered.getSkill().descriptionId().copy().formatted(Formatting.BLUE))
        );
        tooltip.add(Text.literal("Required Gem:").formatted(Formatting.GRAY));
        tooltip.add(
                Text.literal(" ")
                        .append(hovered.getSkill().requiredGem().getName().copy().formatted(Formatting.GREEN))
        );

        if (hovered.isSkillActive()) {
            tooltip.add(Text.literal("Expires in: " + time).formatted(Formatting.AQUA));
        }

        tooltip.add(
                Text.literal(hovered.getSkill().skillId().toString())
                        .formatted(Formatting.DARK_GRAY)
        );
        context.drawTooltip(textRenderer, tooltip, mouseX, mouseY);
    }

    private static String formatSkillName(String path) {
        String[] words = path.replace('_', ' ').split(" ");
        for (int i = 0; i < words.length; i++) {
            if (!words[i].isEmpty()) {
                words[i] = Character.toUpperCase(words[i].charAt(0)) + words[i].substring(1);
            }
        }
        return String.join(" ", words);
    }
}

package org.cobra.moreores.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.cobra.moreores.client.gui.widget.SkillButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {

    @Shadow public abstract boolean isInventoryTabSelected();

    @Unique
    private ButtonWidget moreores$skillButton;

    @Inject(method = "init", at = @At("TAIL"))
    private void moreores$addSkillButton(CallbackInfo ci) {
        HandledScreenAccessor handledScreen = (HandledScreenAccessor) (Object) this;
        ScreenAccessor screen = (ScreenAccessor) (Object) this;

        moreores$skillButton = SkillButtonWidget.create(
                handledScreen.moreores$getX() + 144,
                handledScreen.moreores$getY() + 18
        );
        moreores$skillButton.visible = isInventoryTabSelected();
        screen.moreores$addDrawableChild(moreores$skillButton);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void moreores$updateSkillButton(
            net.minecraft.client.gui.DrawContext context,
            int mouseX,
            int mouseY,
            float delta,
            CallbackInfo ci
    ) {
        if (moreores$skillButton != null) {
            moreores$skillButton.visible = isInventoryTabSelected();
        }
    }
}

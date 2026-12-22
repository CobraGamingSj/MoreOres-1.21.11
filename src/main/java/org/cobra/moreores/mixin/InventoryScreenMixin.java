package org.cobra.moreores.mixin;

import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import org.cobra.moreores.client.gui.widget.SkillButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {

    @Inject(method = "init", at = @At("TAIL"))
    private void moreores$addSkillButton(CallbackInfo ci) {
        HandledScreenAccessor handledScreen = (HandledScreenAccessor) (Object) this;
        ScreenAccessor screen = (ScreenAccessor) (Object) this;

        screen.moreores$addDrawableChild(
                SkillButtonWidget.create(
                        handledScreen.moreores$getX() + 154,
                        handledScreen.moreores$getY() + 60
                )
        );
    }
}

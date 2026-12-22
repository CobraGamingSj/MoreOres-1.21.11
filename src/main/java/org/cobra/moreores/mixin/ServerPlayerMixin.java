package org.cobra.moreores.mixin;

import net.minecraft.server.network.ServerPlayerEntity;
import org.cobra.moreores.core.SkillManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerMixin {
    @Inject(method="tick", at=@At("TAIL"))
    private void moreores$skillTick(CallbackInfo ci) {
        SkillManager.tick((ServerPlayerEntity)(Object)this);
    }
}

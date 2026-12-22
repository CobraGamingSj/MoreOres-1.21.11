package org.cobra.moreores.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import org.cobra.moreores.core.SkillManager;
import org.cobra.moreores.util.Skills;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public class PlayerMixin {
    @Inject(method="attack", at=@At("TAIL"))
    private void moreores$fireSword(Entity target, CallbackInfo ci) {
        PlayerEntity player=(PlayerEntity)(Object)this;
        if (!(player instanceof ServerPlayerEntity serverPlayer) || !(target instanceof LivingEntity living)) return;
        if (!SkillManager.isActive(serverPlayer,Skills.FIRE_SWORD) || !serverPlayer.getMainHandStack().isIn(ItemTags.WEAPON_ENCHANTABLE)) return;
        living.setOnFireFor(15);
    }
}

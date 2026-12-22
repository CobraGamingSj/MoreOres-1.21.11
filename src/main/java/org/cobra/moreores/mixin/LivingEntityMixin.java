package org.cobra.moreores.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.cobra.moreores.core.ImmortalCooldown;
import org.cobra.moreores.core.SkillManager;
import org.cobra.moreores.util.Skills;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique private float moreores$healthBeforeDamage;
    @Inject(method="damage", at=@At("HEAD"))
    private void moreores$captureHealth(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) { moreores$healthBeforeDamage=((LivingEntity)(Object)this).getHealth(); }
    @Inject(method="damage", at=@At("TAIL"))
    private void moreores$lifeSteal(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if(!cir.getReturnValue() || !(source.getAttacker() instanceof ServerPlayerEntity attacker) || !SkillManager.isActive(attacker,Skills.LIFE_STEAL)) return;
        float dealt=moreores$healthBeforeDamage-((LivingEntity)(Object)this).getHealth(); if(dealt>0) attacker.heal(dealt*0.5F);
    }
    @Inject(method="tryUseDeathProtector", at=@At("HEAD"), cancellable=true)
    private void moreores$immortal(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if(!((Object)this instanceof ServerPlayerEntity player) || !SkillManager.isActive(player,Skills.IMMORTAL) || ImmortalCooldown.isOnCooldown(player)) return;
        player.setHealth(1.0F);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,900,1));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION,100,1));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE,800,0));
        ImmortalCooldown.start(player); cir.setReturnValue(true);
    }
}

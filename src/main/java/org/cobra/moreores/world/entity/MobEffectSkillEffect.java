package org.cobra.moreores.world.entity;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import org.cobra.moreores.util.SkillEffect;

public class MobEffectSkillEffect implements SkillEffect {

    private final StatusEffectInstance effect;

    public MobEffectSkillEffect(StatusEffectInstance effect) {
        this.effect = effect;
    }

    @Override
    public void apply(PlayerEntity player) {
        player.addStatusEffect(effect);
    }

    @Override
    public void remove(PlayerEntity player) {
        player.removeStatusEffect(effect.getEffectType());
    }
}

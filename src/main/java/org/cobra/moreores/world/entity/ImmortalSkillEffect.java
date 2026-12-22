package org.cobra.moreores.world.entity;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

public class ImmortalSkillEffect extends MobEffectSkillEffect {

    public ImmortalSkillEffect() {
        super(new StatusEffectInstance(StatusEffects.ABSORPTION, -1, 2, false, false, false));
    }
}

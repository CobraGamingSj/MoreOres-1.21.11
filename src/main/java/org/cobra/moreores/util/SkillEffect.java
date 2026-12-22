package org.cobra.moreores.util;

import net.minecraft.entity.player.PlayerEntity;

public interface SkillEffect {
    void apply(PlayerEntity player);
    void remove(PlayerEntity player);
}

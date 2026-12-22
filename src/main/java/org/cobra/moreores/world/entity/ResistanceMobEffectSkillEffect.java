package org.cobra.moreores.world.entity;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public class ResistanceMobEffectSkillEffect extends MobEffectSkillEffect {

    private final Map<PlayerEntity, Integer> cooldowns = new WeakHashMap<>();
    private final Random random = new Random();

    public ResistanceMobEffectSkillEffect() {
        super(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 0, false, false, false));
    }

    @Override
    public void apply(PlayerEntity user) {
        if (!(user instanceof ServerPlayerEntity player)) {
            return;
        }

        if (player.getHealth() > player.getMaxHealth() / 2.0F) {
            cooldowns.remove(player);
            return;
        }

        int cooldown = cooldowns.getOrDefault(player, 0);

        if (cooldown > 0) {
            cooldowns.put(player, cooldown - 1);
            return;
        }

        super.apply(player);
        cooldowns.put(player, random.nextInt(10, 21));
    }

    @Override
    public void remove(PlayerEntity player) {
        cooldowns.remove(player);
        super.remove(player);
    }
}

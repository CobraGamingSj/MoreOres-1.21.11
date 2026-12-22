package org.cobra.moreores.util;

import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import org.cobra.moreores.item.ModItems;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.world.entity.AttributeModifierSkillEffect;
import org.cobra.moreores.world.entity.FireSwordSkillEffect;
import org.cobra.moreores.world.entity.ImmortalSkillEffect;
import org.cobra.moreores.world.entity.LifeStealSkillEffect;
import org.cobra.moreores.world.entity.MobEffectSkillEffect;
import org.cobra.moreores.world.entity.OreSenseSkillEffect;
import org.cobra.moreores.world.entity.ResistanceMobEffectSkillEffect;

import java.util.List;

public final class Skills {
    private static final long HOURS_PER_DAY = 24L;
    private static final long MILLIS_PER_HOUR = 60L * 60L * 1000L;

    public static final Skill STRENGTH = create(
            "strength",
            null,
            ModItems.CRIMSON_GARNET,
            new MobEffectSkillEffect(
                    new StatusEffectInstance(StatusEffects.STRENGTH, -1, 1, false, false, false)
            ),
            30L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill NIGHT_VISION = create(
            "night_vision",
            STRENGTH,
            ModItems.RADIANT_AMETHYST,
            new MobEffectSkillEffect(
                    new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false)
            ),
            15L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill REGENERATION = create(
            "regeneration",
            STRENGTH,
            ModItems.GRANDIDIERITE,
            new MobEffectSkillEffect(
                    new StatusEffectInstance(StatusEffects.REGENERATION, -1, 1, false, false, false)
            ),
            18L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill RESISTANCE = create(
            "resistance",
            NIGHT_VISION,
            ModItems.CRYSTALLITE,
            new ResistanceMobEffectSkillEffect(),
            3L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill HEALTH_BOOST = create(
            "health_boost",
            RESISTANCE,
            ModItems.ORANGE_ZIRCON,
            new MobEffectSkillEffect(
                    new StatusEffectInstance(StatusEffects.HEALTH_BOOST, -1, 1, false, false, false)
            ),
            21L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill SPEED = create(
            "speed",
            REGENERATION,
            ModItems.OPAL,
            new MobEffectSkillEffect(
                    new StatusEffectInstance(StatusEffects.SPEED, -1, 0, false, false, false)
            ),
            24L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill ORE_SENSE = create(
            "ore_sense",
            SPEED,
            ModItems.ALEXANDRITE,
            new OreSenseSkillEffect(),
            27L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill LIFE_STEAL = create(
            "life_steal",
            ORE_SENSE,
            ModItems.MOONSTONE,
            new LifeStealSkillEffect(),
            30L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill FIRE_SWORD = create(
            "fire_sword",
            HEALTH_BOOST,
            ModItems.LIMESTONE,
            new FireSwordSkillEffect(),
            3L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill KNOCKBACK_RESISTANCE = createForAttribute(
            "knockback_resistance",
            FIRE_SWORD,
            ModItems.RED_BERYL,
            EntityAttributes.KNOCKBACK_RESISTANCE,
            2,
            EntityAttributeModifier.Operation.ADD_VALUE,
            6L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final Skill IMMORTAL = create(
            "immortal",
            LIFE_STEAL,
            ModItems.QUARTSIDIAN,
            new ImmortalSkillEffect(),
            9L * HOURS_PER_DAY * MILLIS_PER_HOUR
    );

    public static final List<Skill> SKILLS = List.of(
            STRENGTH,
            NIGHT_VISION,
            REGENERATION,
            RESISTANCE,
            SPEED,
            HEALTH_BOOST,
            ORE_SENSE,
            FIRE_SWORD,
            LIFE_STEAL,
            KNOCKBACK_RESISTANCE,
            IMMORTAL
    );

    private static Skill create(
            String id,
            Skill prerequisite,
            Item gem,
            SkillEffect effect,
            long duration
    ) {
        return new Skill(
                MoreOresModInitializer.id(id),
                Text.translatable("skill.moreores." + id),
                prerequisite == null ? null : prerequisite.skillId(),
                gem,
                effect,
                duration
        );
    }

    private static Skill createForAttribute(
            String id,
            Skill prerequisite,
            Item gem,
            RegistryEntry<EntityAttribute> attribute,
            double amount,
            EntityAttributeModifier.Operation operation,
            long duration
    ) {
        return create(
                id,
                prerequisite,
                gem,
                new AttributeModifierSkillEffect(
                        MoreOresModInitializer.id(id),
                        attribute,
                        amount,
                        operation
                ),
                duration
        );
    }

    private Skills() {
    }
}

package org.cobra.moreores.world.entity;

import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.util.SkillEffect;

public record AttributeModifierSkillEffect(
        Identifier modifierId,
        RegistryEntry<EntityAttribute> attribute,
        double amount,
        EntityAttributeModifier.Operation operation
) implements SkillEffect {

    public AttributeModifierSkillEffect(
            Identifier modifierId,
            RegistryEntry<EntityAttribute> attribute,
            double amount,
            EntityAttributeModifier.Operation operation
    ) {
        this.modifierId = MoreOresModInitializer.id("skill/" + modifierId.getPath());
        this.attribute = attribute;
        this.amount = amount;
        this.operation = operation;
    }

    @Override
    public void apply(PlayerEntity player) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);

        if (instance == null) {
            return;
        }

        instance.removeModifier(modifierId);
        instance.addPersistentModifier(new EntityAttributeModifier(modifierId, amount, operation));
    }

    @Override
    public void remove(PlayerEntity player) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);

        if (instance != null) {
            instance.removeModifier(modifierId);
        }
    }
}

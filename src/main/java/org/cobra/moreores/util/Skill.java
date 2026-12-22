package org.cobra.moreores.util;

import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;

public record Skill(Identifier skillId, Text descriptionId, @Nullable Identifier prerequisiteId, Item requiredGem, SkillEffect skillEffect, long skillValidityMs) {}

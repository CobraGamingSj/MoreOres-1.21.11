package org.cobra.moreores.client.gui;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.cobra.moreores.client.gui.screen.SkillTreeScreenHandler;
import org.cobra.moreores.util.Skill;

public class SkillHolderSlot extends Slot {

    private final SkillTreeScreenHandler menu;
    private final Skill skill;

    public SkillHolderSlot(
            Inventory inventory,
            SkillTreeScreenHandler menu,
            Skill skill,
            int index,
            int x,
            int y
    ) {
        super(inventory, index, x, y);
        this.menu = menu;
        this.skill = skill;
    }

    public Skill getSkill() {
        return skill;
    }

    public int getSkillIndex() {
        return getIndex();
    }

    public boolean isSkillActive() {
        return menu.isSkillActive(skill);
    }

    public boolean canUnlockSkill() {
        return menu.canUnlockSkill(skill);
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return !isSkillActive()
                && canUnlockSkill()
                && stack.isOf(skill.requiredGem());
    }

    @Override
    public boolean canTakeItems(PlayerEntity player) {
        return !isSkillActive() && super.canTakeItems(player);
    }
}

package org.cobra.moreores.client.gui.screen;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.cobra.moreores.client.gui.SkillHolderSlot;
import org.cobra.moreores.core.SkillManager;
import org.cobra.moreores.core.SkillProgress;
import org.cobra.moreores.util.Skill;
import org.cobra.moreores.util.Skills;

import java.util.List;

public class SkillTreeScreenHandler extends ScreenHandler {

    private final SimpleInventory inventory = new SimpleInventory(Skills.SKILLS.size());
    private final PlayerEntity player;
    private final PropertyDelegate data;
    private final long[] expiresAt = new long[Skills.SKILLS.size()];

    public SkillTreeScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new ArrayPropertyDelegate(2));
    }

    public SkillTreeScreenHandler(
            int syncId,
            PlayerInventory playerInventory,
            PropertyDelegate data
    ) {
        super(ModScreenHandlerType.SKILL_TREE, syncId);

        this.player = playerInventory.player;
        this.data = data;

        addSkillSlots();

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(
                        new Slot(
                                playerInventory,
                                col + row * 9 + 9,
                                48 + col * 18,
                                141 + row * 18
                        )
                );
            }
        }

        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(playerInventory, i, 48 + i * 18, 199));
        }

        addProperties(data);

        if (player instanceof ServerPlayerEntity) {
            refreshSkillStates();
        }
    }

    private void addSkillSlots() {
        addSkillSlot(Skills.STRENGTH, 26, 63, 0);
        addSkillSlot(Skills.NIGHT_VISION, 54, 35, 1);
        addSkillSlot(Skills.REGENERATION, 54, 91, 2);
        addSkillSlot(Skills.RESISTANCE, 94, 35, 3);
        addSkillSlot(Skills.SPEED, 94, 91, 4);
        addSkillSlot(Skills.HEALTH_BOOST, 134, 35, 5);
        addSkillSlot(Skills.ORE_SENSE, 134, 91, 6);
        addSkillSlot(Skills.FIRE_SWORD, 174, 35, 7);
        addSkillSlot(Skills.LIFE_STEAL, 174, 91, 8);
        addSkillSlot(Skills.KNOCKBACK_RESISTANCE, 214, 35, 9);
        addSkillSlot(Skills.IMMORTAL, 214, 91, 10);
    }

    private void addSkillSlot(Skill skill, int x, int y, int index) {
        addSlot(new SkillHolderSlot(inventory, this, skill, index, x, y));
    }

    public void refreshSkillStates() {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) {
            return;
        }

        int unlocked = 0;
        int active = 0;

        for (int i = 0; i < Skills.SKILLS.size(); i++) {
            Skill skill = Skills.SKILLS.get(i);
            SkillProgress progress = SkillManager.getData(serverPlayer)
                    .getSkillProgress(skill.skillId());

            if (progress.isUnlocked()) {
                unlocked |= 1 << i;
            }

            if (progress.isActive()) {
                active |= 1 << i;
                inventory.setStack(i, progress.getGem().copy());
                expiresAt[i] = progress.getExpiresAt();
            } else {
                inventory.setStack(i, ItemStack.EMPTY);
                expiresAt[i] = 0L;
            }
        }

        data.set(0, unlocked);
        data.set(1, active);
    }

    public void applySkillExpirations(List<Long> values) {
        for (int i = 0; i < expiresAt.length; i++) {
            expiresAt[i] = i < values.size() ? values.get(i) : 0L;
        }
    }

    public long getExpiresAt(int index) {
        return expiresAt[index];
    }

    public int getSkillIndex(Skill skill) {
        return Skills.SKILLS.indexOf(skill);
    }

    public boolean isSkillUnlocked(Skill skill) {
        int index = getSkillIndex(skill);
        return index >= 0 && (data.get(0) & (1 << index)) != 0;
    }

    public boolean isSkillActive(Skill skill) {
        int index = getSkillIndex(skill);
        return index >= 0 && (data.get(1) & (1 << index)) != 0;
    }

    public boolean canUnlockSkill(Skill skill) {
        if (isSkillUnlocked(skill)) {
            return true;
        }

        if (skill.prerequisiteId() == null) {
            return true;
        }

        for (int i = 0; i < Skills.SKILLS.size(); i++) {
            Skill prerequisite = Skills.SKILLS.get(i);

            if (prerequisite.skillId().equals(skill.prerequisiteId())) {
                return (data.get(0) & (1 << i)) != 0;
            }
        }

        return false;
    }

    @Override
    public void onSlotClick(
            int slotIndex,
            int button,
            SlotActionType actionType,
            PlayerEntity player
    ) {
        super.onSlotClick(slotIndex, button, actionType, player);

        if (player.getEntityWorld().isClient()
                || slotIndex < 0
                || slotIndex >= Skills.SKILLS.size()
                || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return;
        }

        Slot slot = slots.get(slotIndex);

        if (!(slot instanceof SkillHolderSlot skillSlot)
                || skillSlot.isSkillActive()
                || !skillSlot.canUnlockSkill()) {
            return;
        }

        ItemStack stack = skillSlot.getStack();

        if (stack.isEmpty() || !stack.isOf(skillSlot.getSkill().requiredGem())) {
            return;
        }

        SkillManager.activateFromSlot(serverPlayer, skillSlot.getSkill(), skillSlot);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }
}

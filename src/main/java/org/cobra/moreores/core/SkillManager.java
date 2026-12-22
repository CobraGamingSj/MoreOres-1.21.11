package org.cobra.moreores.core;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.client.gui.SkillHolderSlot;
import org.cobra.moreores.client.gui.screen.SkillTreeScreenHandler;
import org.cobra.moreores.data.ModAttachmentTypes;
import org.cobra.moreores.networking.SkillStatePayload;
import org.cobra.moreores.util.Skill;
import org.cobra.moreores.util.SkillEffect;
import org.cobra.moreores.util.Skills;

import java.util.List;

public final class SkillManager {

    private SkillManager() {
    }

    /**
     * Gets the persistent skill data belonging to this player.
     */
    public static PlayerSkillData getData(ServerPlayerEntity player) {
        return player.getAttachedOrCreate(
                ModAttachmentTypes.PLAYER_SKILL_DATA
        );
    }

    /**
     * Checks whether the player has permanently unlocked the skill.
     */
    public static boolean isUnlocked(
            ServerPlayerEntity player,
            Skill skill
    ) {
        return isUnlocked(player, skill.skillId());
    }

    public static boolean isUnlocked(
            ServerPlayerEntity player,
            Identifier skillId
    ) {
        return getData(player)
                .getSkillProgress(skillId)
                .isUnlocked();
    }

    /**
     * Checks whether the skill is currently active.
     */
    public static boolean isActive(
            ServerPlayerEntity player,
            Skill skill
    ) {
        SkillProgress progress =
                getData(player).getSkillProgress(skill.skillId());

        return progress.isActive();
    }

    /**
     * Checks whether the player is allowed to unlock the skill.
     *
     * Unlocking is permanent.
     *
     * Physical gems do NOT determine whether a prerequisiteId
     * is unlocked.
     */
    public static boolean canUnlock(
            ServerPlayerEntity player,
            Skill skill
    ) {
        PlayerSkillData data = getData(player);

        SkillProgress progress =
                data.getSkillProgress(skill.skillId());

        if (progress.isUnlocked()) {
            return false;
        }

        if (skill.prerequisiteId() == null) {

            return true;
        }

        return data.isUnlocked(skill.prerequisiteId());
    }

    /**
     * Deactivates a skill.
     *
     * This removes the skillEffect and returns the stored gemstone
     * to the player's inventory.
     */
    public static void deactivate(
            ServerPlayerEntity player,
            Skill skill
    ) {
        PlayerSkillData data = getData(player);

        SkillProgress progress =
                data.getSkillProgress(skill.skillId());

        if (!progress.isActive()
                && progress.getGem().isEmpty()) {
            return;
        }

        SkillEffect effect = skill.skillEffect();

        if (effect != null) {
            effect.remove(player);
        }

        progress.setUnlocked(false);
        progress.clearActivation();
    }

    /**
     * Called periodically on the server.
     *
     * Checks all currently active skills and removes
     * expired ones.
     */
    public static void tick(ServerPlayerEntity player) {

        PlayerSkillData data = getData(player);

        boolean changed = false;

        for (Skill skill : Skills.SKILLS) {

            SkillProgress progress =
                    data.getSkillProgress(skill.skillId());

            if (!progress.hasExpired()) {
                continue;
            }

            deactivate(player, skill);
            changed = true;
        }

        if (changed) {
            if (player.currentScreenHandler instanceof SkillTreeScreenHandler menu) {
                menu.refreshSkillStates();
            }

            sendSkillState(player);
        }

        OreSenseManager.tick(player);
    }

    public static boolean activateFromSlot(
            ServerPlayerEntity player,
            Skill skill,
            SkillHolderSlot slot
    ) {
        PlayerSkillData data = getData(player);

        SkillProgress progress =
                data.getSkillProgress(skill.skillId());

        if (progress.isActive()) {
            return false;
        }

        if (!progress.isUnlocked()) {
            if (!canUnlock(player, skill)) {
                return false;
            }
        }

        ItemStack gem = slot.getStack();

        if (gem.isEmpty() || !gem.isOf(skill.requiredGem())) {
            return false;
        }

        ItemStack storedGem = gem.copy();
        storedGem.setCount(1);

        ItemStack remainder = gem.copy();
        remainder.decrement(1);
        slot.setStack(ItemStack.EMPTY);
        if (!remainder.isEmpty()) {
            player.getInventory().insertStack(remainder);
            if (!remainder.isEmpty()) {
                player.dropItem(remainder, false);
            }
        }

        progress.setUnlocked(true);

        progress.setGem(storedGem);

        progress.setExpiresAt(
                System.currentTimeMillis() + skill.skillValidityMs()
        );

        SkillEffect effect = skill.skillEffect();

        if (effect != null) {
            effect.apply(player);
            MoreOresModInitializer.LOGGER.info("Skill {} | unlocked={} | gemEmpty={} | expiresAt={} | active={}",
                    skill.skillId(), progress.isUnlocked(), progress.getGem().isEmpty(), progress.getExpiresAt(), progress.isActive());
        }

        if (player.currentScreenHandler instanceof SkillTreeScreenHandler menu) {
            menu.refreshSkillStates();
        }

        sendSkillState(player);

        return true;
    }

    public static void reapplyActiveEffects(ServerPlayerEntity player) {
        PlayerSkillData data = getData(player);

        MoreOresModInitializer.LOGGER.info("Respawned Player: {}", player.getName().getString());

        for (Skill skill : Skills.SKILLS) {
            SkillProgress progress =
                    data.getSkillProgress(skill.skillId());

            MoreOresModInitializer.LOGGER.info("Skill {} | unlocked={} | gemEmpty={} | expiresAt={} | active={}",
                    skill.skillId(), progress.isUnlocked(), progress.getGem().isEmpty(), progress.getExpiresAt(), progress.isActive());

            if (!progress.isActive()) {
                continue;
            }

            SkillEffect effect = skill.skillEffect();

            if (effect != null) {
                MoreOresModInitializer.LOGGER.info("Reapplying skillEffect: {}", skill.skillId());
                effect.apply(player);
            } else {
                MoreOresModInitializer.LOGGER.info("No skillEffect configured: {}", skill.skillId());
            }
        }

        sendSkillState(player);
    }

    public static void sendSkillState(ServerPlayerEntity player) {

        PlayerSkillData data = getData(player);

        List<ItemStack> gems = Skills.SKILLS.stream()
                .map(skill -> {
                    SkillProgress progress =
                            data.getSkillProgress(skill.skillId());

                    if (progress.isActive()) {
                        return progress.getGem().copy();
                    }

                    return ItemStack.EMPTY;
                })
                .toList();

        List<Long> expiresAt = Skills.SKILLS.stream()
                .map(skill -> {
                    SkillProgress progress =
                            data.getSkillProgress(skill.skillId());

                    if (progress.isActive()) {
                        return progress.getExpiresAt();
                    }

                    return 0L;
                })
                .toList();

        ServerPlayNetworking.send(
                player,
                new SkillStatePayload(expiresAt)
        );
    }
}


package org.cobra.moreores.core;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ImmortalCooldown {

    private static final long COOLDOWN_MS = 10_000L;

    private static final Map<UUID, Long> COOLDOWNS =
            new HashMap<>();

    private ImmortalCooldown() {
    }

    public static boolean isOnCooldown(ServerPlayerEntity player) {
        Long expiresAt = COOLDOWNS.get(player.getUuid());

        if (expiresAt == null) {
            return false;
        }

        if (System.currentTimeMillis() >= expiresAt) {
            COOLDOWNS.remove(player.getUuid());
            return false;
        }

        return true;
    }

    public static void start(ServerPlayerEntity player) {
        COOLDOWNS.put(
                player.getUuid(),
                System.currentTimeMillis() + COOLDOWN_MS
        );
    }
}
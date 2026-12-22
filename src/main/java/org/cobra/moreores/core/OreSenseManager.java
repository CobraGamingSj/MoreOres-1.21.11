package org.cobra.moreores.core;

import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.text.Text;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import org.cobra.moreores.registry.ModBlockTags;
import org.cobra.moreores.util.Skills;

import java.util.*;

public final class OreSenseManager {

    private static final long COOLDOWN_MS = 300_000L;
    private static final long ROOM_DURATION_MS = 45_000L;

    private static final long RETURN_DELAY_MS = 1500L;

    private static final int ROOM_RADIUS = 5;
    private static final int ROOM_HEIGHT = 3;

    private static final Map<UUID, Long> NEXT_SCAN = new HashMap<>();
    private static final Map<UUID, ActiveVisit> ACTIVE_VISITS = new HashMap<>();

    private OreSenseManager() {}


    public static void tick(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();

        if (ACTIVE_VISITS.containsKey(uuid)) {
            tickReturn(player);
            return;
        }

        if (!SkillManager.isActive(player, Skills.ORE_SENSE)) {
            NEXT_SCAN.remove(uuid);
            return;
        }

        long now = System.currentTimeMillis();
        Long nextScan = NEXT_SCAN.get(uuid);

        if (nextScan == null || now >= nextScan) {
            NEXT_SCAN.put(uuid, now + COOLDOWN_MS);
            detectOre(player);
        }
    }

    private static void tickReturn(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        ActiveVisit visit = ACTIVE_VISITS.get(uuid);

        if (visit == null) {
            return;
        }

        long now = System.currentTimeMillis();
        ServerWorld roomLevel = player.getEntityWorld().getServer().getWorld(visit.roomDimension());

        boolean allOresMined = roomLevel != null
                && !visit.orePositions().isEmpty()
                && visit.orePositions().stream().allMatch(pos ->
                roomLevel.getBlockState(pos).isAir());

        long allMinedAt = visit.allMinedAt();

        if (allOresMined && allMinedAt == 0L) {
            allMinedAt = now;

            visit = new ActiveVisit(
                    visit.dimension(),
                    visit.x(), visit.y(), visit.z(),
                    visit.yaw(), visit.pitch(),
                    visit.roomDimension(),
                    visit.originalBlocks(),
                    visit.orePositions(),
                    visit.returnAt(),
                    allMinedAt
            );

            ACTIVE_VISITS.put(uuid, visit);
        }

        boolean shouldReturn = now >= visit.returnAt()
                || (allMinedAt != 0L
                && now - allMinedAt >= RETURN_DELAY_MS);

        if (!shouldReturn) {
            return;
        }

        ACTIVE_VISITS.remove(uuid);

        ServerWorld originalLevel = player.getEntityWorld().getServer().getWorld(visit.dimension());

        if (originalLevel != null) {
            player.teleport(
                    originalLevel,
                    visit.x(), visit.y(), visit.z(),
                    Set.of(),
                    visit.yaw(), visit.pitch(),
                    false
            );
        }

        restoreRoom(player, visit);
        NEXT_SCAN.put(uuid, System.currentTimeMillis() + COOLDOWN_MS);
     }

    public static void detectOre(ServerPlayerEntity player) {
        ServerWorld level = player.getEntityWorld();
        BlockPos center = player.getBlockPos();

        int minX = (center.getX() >> 4) << 4;
        int minZ = (center.getZ() >> 4) << 4;

        BlockPos min = new BlockPos(minX, level.getBottomY(), minZ);
        BlockPos max = new BlockPos(
                minX + 15,
                level.getBottomY() + level.getDimension().height() - 1,
                minZ + 15
        );

        BlockPos target = null;
        int matches = 0;
        for (BlockPos pos : BlockPos.iterate(min, max)) {
            if (!level.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                continue;
            }

            if (!level.getBlockState(pos).isIn(ModBlockTags.ORE_SENSE_TARGETS)) {
                continue;
            }

            matches++;

            if (player.getRandom().nextInt(matches) == 0) {
                target = pos.toImmutable();
            }
        }

        if (target != null) {
            teleportToOre(player, level, target);
        }
    }

    private static void teleportToOre(
            ServerPlayerEntity player,
            ServerWorld level,
            BlockPos orePos
    ) {
        Map<BlockPos, BlockState> originalBlocks = new HashMap<>();

        Set<BlockPos> orePositions = new HashSet<>();

        BlockPos spawn = createRoom(level, orePos, player, originalBlocks, orePositions);

        player.sendMessage(Text.literal(
                "Tracked ores: " + orePositions.size()
        ), true);

        if (spawn == null) {
            restoreBlocks(level, originalBlocks);

            player.sendMessage(
                    Text.literal("Couldn't create a safe ore viewing room.")
                            .formatted(Formatting.RED),
                    true
            );
            return;
        }

        UUID uuid = player.getUuid();

        ACTIVE_VISITS.put(uuid, new ActiveVisit(
                player.getEntityWorld().getRegistryKey(),
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYaw(),
                player.getPitch(),
                level.getRegistryKey(),
                originalBlocks,
                orePositions,
                System.currentTimeMillis() + ROOM_DURATION_MS,
                0L
        ));

        player.sendMessage(Text.literal("Ore Found!").formatted(Formatting.AQUA, Formatting.BOLD), true);

        player.sendMessage(Text.literal("X: " + orePos.getX() + " Y: " + orePos.getY() + " Z: " + orePos.getZ()).formatted(Formatting.YELLOW), true);



        double dx = orePos.getX() + 0.5 - (spawn.getX() + 0.5);
        double dy = orePos.getY() + 0.5 - (spawn.getY() + 1.0);
        double dz = orePos.getZ() + 0.5 - (spawn.getZ() + 0.5);

        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(
                Math.atan2(dy, horizontalDistance)
        );

        player.teleport(
                level,
                spawn.getX() + 0.5,
                spawn.getY(),
                spawn.getZ() + 0.5,
                Set.of(),
                yaw,
                pitch,
                false
        );
    }

    private static BlockPos createRoom(
            ServerWorld level,
            BlockPos orePos,
            ServerPlayerEntity player,
            Map<BlockPos, BlockState> originalBlocks,
            Set<BlockPos> orePositions
    ) {
        int floorY = orePos.getY() - 1;
        int topY = orePos.getY() + ROOM_HEIGHT - 1;

        if (floorY < level.getBottomY() || topY >= level.getBottomY() + level.getDimension().height()) {
            return null;
        }

        for (int x = -ROOM_RADIUS; x < ROOM_RADIUS; x++) {
            for (int z = -ROOM_RADIUS; z < ROOM_RADIUS; z++) {
                for (int y = floorY; y <= topY; y++) {
                    BlockPos pos = new BlockPos(
                            orePos.getX() + x,
                            y,
                            orePos.getZ() + z
                    );

                    if (!level.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                        return null;
                    }

                    BlockState state = level.getBlockState(pos);

                    if (state.isIn(ModBlockTags.ORE_SENSE_TARGETS)) {
                        orePositions.add(pos.toImmutable());
                        continue;
                    }

                    if (!state.getFluidState().isEmpty()
                            || level.getBlockEntity(pos) != null
                            || state.getHardness(level, pos) < 0) {
                        return null;
                    }
                }
            }
        }

        for (int x = -ROOM_RADIUS; x < ROOM_RADIUS; x++) {
            for (int z = -ROOM_RADIUS; z < ROOM_RADIUS; z++) {
                BlockPos floor = new BlockPos(
                        orePos.getX() + x,
                        floorY,
                        orePos.getZ() + z
                );

                BlockState floorState = level.getBlockState(floor);

                if (!floorState.isIn(ModBlockTags.ORE_SENSE_TARGETS)) {
                    originalBlocks.put(floor.toImmutable(), floorState);
                }

                for (int y = orePos.getY(); y <= topY; y++) {
                    BlockPos pos = new BlockPos(
                            orePos.getX() + x,
                            y,
                            orePos.getZ() + z
                    );

                    BlockState state = level.getBlockState(pos);

                    if (state.isAir()
                            || state.isIn(ModBlockTags.ORE_SENSE_TARGETS)) {
                        continue;
                    }

                    originalBlocks.put(pos.toImmutable(), state);
                    level.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
                }
            }
        }

        for (int x = -ROOM_RADIUS; x < ROOM_RADIUS; x++) {
            for (int z = -ROOM_RADIUS; z < ROOM_RADIUS; z++) {
                for (int y = orePos.getY(); y <= topY - 1; y++) {
                    BlockPos feet = new BlockPos(
                            orePos.getX() + x,
                            y,
                            orePos.getZ() + z
                    );

                    if (isSafePosition(level, feet, player)) {
                        return feet.toImmutable();
                    }
                }
            }
        }

        return null;
    }

    private static boolean isSafePosition(
            ServerWorld level,
            BlockPos feet,
            ServerPlayerEntity player
    ) {
        BlockPos head = feet.up();
        BlockPos floor = feet.down();

        BlockState feetState = level.getBlockState(feet);
        BlockState headState = level.getBlockState(head);
        BlockState floorState = level.getBlockState(floor);

        if (!feetState.getCollisionShape(level, feet).isEmpty()
                || !headState.getCollisionShape(level, head).isEmpty()
                || floorState.getCollisionShape(level, floor).isEmpty()) {
            return false;
        }

        if (!feetState.getFluidState().isEmpty()
                || !headState.getFluidState().isEmpty()
                || !floorState.getFluidState().isEmpty()) {
            return false;
        }

        double x = feet.getX() + 0.5;
        double y = feet.getY();
        double z = feet.getZ() + 0.5;

        var box = player.getBoundingBox().offset(
                x - player.getX(),
                y - player.getY(),
                z - player.getZ()
        );

        return level.isSpaceEmpty(player, box);
    }

    private static void restoreRoom(ServerPlayerEntity player, ActiveVisit visit) {
        ServerWorld roomLevel = player.getEntityWorld().getServer().getWorld(visit.roomDimension());

        if (roomLevel != null) {
            restoreBlocks(roomLevel, visit.originalBlocks());
        }
    }

    private static void restoreBlocks(
            ServerWorld level,
            Map<BlockPos, BlockState> originalBlocks
    ) {
        for (Map.Entry<BlockPos, BlockState> entry : originalBlocks.entrySet()) {
            level.setBlockState(entry.getKey(), entry.getValue(), 3);
        }

        originalBlocks.clear();
    }

    public static void onDisconnect(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        ActiveVisit visit = ACTIVE_VISITS.remove(uuid);

        if (visit != null) {
            restoreRoom(player, visit);
        }

        NEXT_SCAN.remove(uuid);
    }

    private record ActiveVisit(
            RegistryKey<World> dimension, double x, double y, double z,
            float yaw, float pitch, RegistryKey<World> roomDimension,
            Map<BlockPos, BlockState> originalBlocks, Set<BlockPos> orePositions, long returnAt, long allMinedAt) {}
}

package org.cobra.moreores.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;
import org.cobra.moreores.item.ModItems;
import org.jspecify.annotations.Nullable;

public class GemArrowEntity extends PersistentProjectileEntity {
    public GemArrowEntity(EntityType<? extends PersistentProjectileEntity> entityType, World world) {
        super(entityType, world);
    }

    public GemArrowEntity(World world, LivingEntity owner, ItemStack stack, @Nullable ItemStack shotFrom) {
        super(ModEntityTypes.GEM_ARROW, owner, world, stack, shotFrom);
    }

    @Override
    protected ItemStack getDefaultItemStack() {
        return new ItemStack(ModItems.GEM_ARROW);
    }

//    @Override
//    protected void onHitBlock(BlockHitResult hitResult) {
//        if(!(level() instanceof ServerLevel level)) return;
//        PrimedTnt tnt = new PrimedTnt(EntityTypes.TNT, level);
//        if(!level.getBlockState(hitResult.getBlockPos()).isAir()) {
//            tnt.setPos(this.getX(), this.getY(), this.getZ() + 1);
//            tnt.setFuse(0);
//            level.addFreshEntity(tnt);
//            return;
//        } else {
//            tnt.discard();
//            this.discard();
//        }
//        super.onHitBlock(hitResult);
//    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        Entity entity = entityHitResult.getEntity();
        World world = entity.getEntityWorld();

        if(world.isClient())return;

        entity.damage((ServerWorld) world, entity.getDamageSources().arrow(this, null), 5);
        LightningEntity lightningEntity = new LightningEntity(EntityType.LIGHTNING_BOLT, world);
        lightningEntity.setPos(entity.getX(), entity.getY(), entity.getZ());
        world.spawnEntity(lightningEntity);

        int randomSpawnTime = world.getRandom().nextBetween(10, 20);
        double newYPos;
        if (!(entity instanceof PlayerEntity player)) {
            newYPos = (entity.getY() * randomSpawnTime) / 20;
            entity.setPos(entity.getX(), newYPos, entity.getZ());
        } else {
            newYPos = (player.getY() + randomSpawnTime);
            player.setPos(player.getX(), newYPos, player.getZ());
        }
        this.discard();
        super.onEntityHit(entityHitResult);
    }
}
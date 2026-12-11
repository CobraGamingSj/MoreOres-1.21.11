package org.cobra.moreores.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import org.cobra.moreores.block.entity.gem.machine.AbstractGemMachineBlockEntity;
import org.jspecify.annotations.Nullable;

public abstract class AbstractGemMachineBlock<T extends AbstractGemMachineBlockEntity<?>> extends BlockWithEntity implements BlockEntityProvider {
    T blockEntity;

    public AbstractGemMachineBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return null;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return blockEntity;
    }
}
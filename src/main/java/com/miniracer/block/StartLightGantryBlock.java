package com.miniracer.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Overhead start-light gantry block:
 * STAGE 0 = off, STAGE 1..5 = red lights building up, STAGE 6 = green GO!
 */
public class StartLightGantryBlock extends Block {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 6);

    public StartLightGantryBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }
}

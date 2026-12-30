package org.geysermc.mappings.generator;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.geysermc.mappings.FileType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ParticleDustColorsGenerator extends MappingsGenerator<List<Integer>> {

    public ParticleDustColorsGenerator(PackOutput output) {
        super(output, FileType.PARTICLE_DUST_COLORS);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        BlockColors colors = BlockColors.createDefault();
        List<Integer> colours = new ArrayList<>();
        for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
            colours.add(computeColorForState(colors, state));
        }
        return saveFile(cache, colours);
    }

    @Override
    public String getName() {
        return "Particle Dust Colours Generator";
    }

    // Code adjusted from Mojang's FallingDustParticle#createParticle (need to replace ClientLevel with BlockAndTintGetter.EMPTY)
    private static int computeColorForState(BlockColors colors, BlockState state) {
        if (!state.isAir() && state.getRenderShape() == RenderShape.INVISIBLE) {
            return ARGB.white(255);
        }

        BlockPos pos = new BlockPos(0, 0, 0);
        int tintColor;
        if (state.getBlock() instanceof FallingBlock fallingBlock) {
            tintColor = fallingBlock.getDustColor(state, BlockAndTintGetter.EMPTY, pos);
        } else {
            BlockTintSource tintSource = colors.getTintSource(state, 0);
            if (tintSource != null) {
                tintColor = tintSource.colorAsTerrainParticle(state, BlockAndTintGetter.EMPTY, pos);
            } else {
                tintColor = state.getMapColor(BlockAndTintGetter.EMPTY, pos).col;
            }
        }

        float r = (tintColor >> 16 & 0xFF) / 255.0F;
        float g = (tintColor >> 8 & 0xFF) / 255.0F;
        float b = (tintColor & 0xFF) / 255.0F;
        return ARGB.colorFromFloat(1.0F, r, g, b);
    }
}

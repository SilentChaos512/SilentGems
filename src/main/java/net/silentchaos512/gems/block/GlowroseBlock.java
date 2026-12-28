package net.silentchaos512.gems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.silentchaos512.gems.GemsConfig;
import net.silentchaos512.gems.setup.Gems;

public class GlowroseBlock extends FlowerBlock implements IGemBlock {
    private final Gems gem;

    public GlowroseBlock(Gems gem, Properties properties) {
        super(makeEffectList(MobEffects.GLOWING, 8), properties);
        this.gem = gem;
    }

    @Override
    public Gems getGem() {
        return gem;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter worldIn, BlockPos pos) {
        return super.mayPlaceOn(state, worldIn, pos)
                || state.is(BlockTags.BASE_STONE_NETHER)
                || state.getBlock() == Blocks.NETHER_QUARTZ_ORE
                || state.is(BlockTags.NYLIUM)
                || state.is(Tags.BlockItems.END_STONES.block());
    }

    @Override
    public MutableComponent getName() {
        return getGemBlockName();
    }

    @Override
    public MutableComponent getGemBlockName() {
        return Component.translatable("block.silentgems.glowrose", this.gem.getDisplayName());
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return GemsConfig.COMMON.glowroseNormalLight.get();
    }
}

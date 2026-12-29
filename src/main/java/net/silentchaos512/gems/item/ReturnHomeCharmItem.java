package net.silentchaos512.gems.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.silentchaos512.gems.GemsConfig;
import net.silentchaos512.gems.SilentGems;
import net.silentchaos512.gems.block.teleporter.AbstractTeleporterBlock;
import net.silentchaos512.gems.block.teleporter.TeleporterAnchorBlock;
import net.silentchaos512.gems.setup.Gems;
import net.silentchaos512.gems.setup.GemsDataComponents;
import net.silentchaos512.gems.util.IGem;
import net.silentchaos512.lib.util.DimPos;
import net.silentchaos512.lib.util.TeleportUtils;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * Bind it to a teleporter or anchor, then hold use and release to return there from anywhere. The linked position is
 * the teleporter block itself; the player arrives on top of it.
 */
public class ReturnHomeCharmItem extends Item implements IGem {
    private static final int USE_DURATION = 72000;

    private final Gems gem;

    public ReturnHomeCharmItem(Gems gem, Properties properties) {
        super(properties);
        this.gem = gem;
    }

    @Override
    public Gems getGem() {
        return this.gem;
    }

    @Override
    public Component getName(ItemStack stack) {
        return text("name", this.gem.getDisplayName());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltipAdder, TooltipFlag flag) {
        DimPos home = stack.get(GemsDataComponents.LINKED_POS);
        if (home != null) {
            tooltipAdder.accept(text("desc").withStyle(ChatFormatting.ITALIC));
            tooltipAdder.accept(text("boundTo", home.toString()).withStyle(ChatFormatting.GRAY));
        } else {
            tooltipAdder.accept(text("notBound").withStyle(ChatFormatting.ITALIC));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Block block = level.getBlockState(pos).getBlock();
        if (!(block instanceof AbstractTeleporterBlock)) {
            return super.useOn(context);
        }

        if (!level.isClientSide()) {
            Player player = context.getPlayer();
            Component problem = getBindingProblem(block);
            if (problem == null) {
                context.getItemInHand().set(GemsDataComponents.LINKED_POS, DimPos.of(pos, level.dimension()));
                level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 0.8f);
            }
            if (player != null) {
                player.sendOverlayMessage(problem != null ? problem : text("bound"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    private Component getBindingProblem(Block block) {
        if (block instanceof TeleporterAnchorBlock && !GemsConfig.COMMON.returnHomeAllowAnchors.get()) {
            return text("anchorsNotAllowed");
        }
        if (block instanceof IGem gemBlock && gemBlock.getGem() != this.gem && GemsConfig.COMMON.returnHomeSameGemOnly.get()) {
            return text("gemsMustMatch");
        }
        return null;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).has(GemsDataComponents.LINKED_POS)) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(text("notBound"));
            }
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        // Let the player know they can release the charm
        if (!level.isClientSide() && USE_DURATION - remainingTicks == GemsConfig.COMMON.returnHomeUseTime.get()) {
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.2f);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTicks) {
        if (USE_DURATION - remainingTicks < GemsConfig.COMMON.returnHomeUseTime.get()) {
            return false;
        }
        if (entity instanceof ServerPlayer player) {
            Component problem = tryReturnHome(stack, player);
            if (problem != null) {
                player.sendOverlayMessage(problem);
                return false;
            }
        }
        return true;
    }

    /**
     * Teleports the player to the linked teleporter, if it is still there and there is room to stand on it.
     *
     * @return The reason the player could not be teleported, or null if they were
     */
    @Nullable
    public static Component tryReturnHome(ItemStack stack, ServerPlayer player) {
        DimPos home = stack.get(GemsDataComponents.LINKED_POS);
        if (home == null) {
            return text("notBound");
        }

        // Empty if the dimension no longer exists
        if (!(home.getPosLevel(player.level()).orElse(null) instanceof ServerLevel destination)
                || !(destination.getBlockState(home.getPos()).getBlock() instanceof AbstractTeleporterBlock)) {
            return text("noTeleporter");
        }

        BlockPos target = home.getPos().above();
        Vec3 feet = Vec3.atBottomCenterOf(target);
        if (!destination.noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(feet))) {
            return text("notSafe");
        }

        playTeleportSound(player.level(), player.blockPosition());
        player.stopRiding();
        player.resetFallDistance();
        TeleportUtils.teleport(player, DimPos.of(target, home.dimension()), null);
        playTeleportSound(destination, target);
        return null;
    }

    private static void playTeleportSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    private static MutableComponent text(String key, Object... args) {
        String base = "item." + SilentGems.MOD_ID + ".return_home_charm";
        return Component.translatable("name".equals(key) ? base : base + "." + key, args);
    }
}

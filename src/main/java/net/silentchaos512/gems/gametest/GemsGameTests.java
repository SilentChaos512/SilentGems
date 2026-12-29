package net.silentchaos512.gems.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gems.GemsConfig;
import net.silentchaos512.gems.SilentGems;
import net.silentchaos512.gems.setup.Gems;
import net.silentchaos512.gems.setup.GemsBlocks;
import net.silentchaos512.gems.setup.GemsDataComponents;
import net.silentchaos512.lib.util.DimPos;
import net.silentchaos512.lib.util.TeleportUtils;

import java.util.function.Consumer;

/**
 * Run with the gameTestServer task.
 */
public final class GemsGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, SilentGems.MOD_ID);
    private static final BlockPos TELEPORTER = new BlockPos(0, 1, 0);

    static {
        FUNCTIONS.register("return_home_charm_teleporter", () -> helper -> returnsHome(helper, Gems.RUBY.getTeleporter().get()));
        FUNCTIONS.register("return_home_charm_anchor", () -> helper -> returnsHome(helper, GemsBlocks.TELEPORTER_ANCHOR.get()));
        FUNCTIONS.register("return_home_charm_other_dimension", () -> GemsGameTests::returnsFromOtherDimension);
        FUNCTIONS.register("return_home_charm_refuses_bad_destination", () -> GemsGameTests::refusesBadDestination);
    }

    private GemsGameTests() {}

    public static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(GemsGameTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(SilentGems.getId("default"));
        for (var function : FUNCTIONS.getEntries()) {
            event.registerTest(function.getId(), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, function.getId()),
                    new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 20, 0, true)
            ));
        }
    }

    private static void returnsHome(GameTestHelper helper, Block teleporter) {
        ServerPlayer player = playerWithBoundCharm(helper, teleporter);
        Vec3 away = moveAway(helper, player);

        holdCharm(player, GemsConfig.COMMON.returnHomeUseTime.get() - 1);
        helper.assertTrue(player.position().distanceTo(away) < 0.01, "Teleported after releasing the charm too early");

        holdCharm(player, GemsConfig.COMMON.returnHomeUseTime.get());
        assertHome(helper, player);
        helper.succeed();
    }

    private static void returnsFromOtherDimension(GameTestHelper helper) {
        ServerPlayer player = playerWithBoundCharm(helper, Gems.RUBY.getTeleporter().get());
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "The Nether is missing");
        TeleportUtils.teleport(player, DimPos.of(0, 100, 0, Level.NETHER), null);
        helper.assertTrue(player.level() == nether, "Could not move the player to the Nether");

        holdCharm(player, GemsConfig.COMMON.returnHomeUseTime.get());
        assertHome(helper, player);
        helper.succeed();
    }

    private static void refusesBadDestination(GameTestHelper helper) {
        ServerPlayer player = playerWithBoundCharm(helper, Gems.RUBY.getTeleporter().get());
        Vec3 away = moveAway(helper, player);

        helper.setBlock(TELEPORTER.above(2), Blocks.STONE);
        holdCharm(player, GemsConfig.COMMON.returnHomeUseTime.get());
        helper.assertTrue(player.position().distanceTo(away) < 0.01, "Teleported into a block");

        helper.setBlock(TELEPORTER.above(2), Blocks.AIR);
        helper.setBlock(TELEPORTER, Blocks.STONE);
        holdCharm(player, GemsConfig.COMMON.returnHomeUseTime.get());
        helper.assertTrue(player.position().distanceTo(away) < 0.01, "Teleported to a teleporter that is gone");
        helper.succeed();
    }

    /**
     * Binds a charm by using it on the teleporter, the way a player would.
     */
    @SuppressWarnings("removal") // Teleporting needs a player with a connection
    private static ServerPlayer playerWithBoundCharm(GameTestHelper helper, Block teleporter) {
        helper.setBlock(TELEPORTER, teleporter);
        BlockPos pos = helper.absolutePos(TELEPORTER);

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack charm = new ItemStack(Gems.RUBY.getReturnHomeCharm());
        player.setItemInHand(InteractionHand.MAIN_HAND, charm);
        player.snapTo(Vec3.atBottomCenterOf(pos.above()));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));

        DimPos linked = player.getMainHandItem().get(GemsDataComponents.LINKED_POS);
        helper.assertTrue(DimPos.of(pos, helper.getLevel().dimension()).equals(linked), "Charm was not bound to the teleporter: " + linked);
        return player;
    }

    private static Vec3 moveAway(GameTestHelper helper, ServerPlayer player) {
        Vec3 away = Vec3.atBottomCenterOf(helper.absolutePos(TELEPORTER.above(20)));
        player.teleportTo(away.x, away.y, away.z);
        return away;
    }

    private static void holdCharm(ServerPlayer player, int ticks) {
        ItemStack charm = player.getMainHandItem();
        int remaining = charm.getUseDuration(player) - ticks;
        charm.releaseUsing(player.level(), player, remaining);
    }

    private static void assertHome(GameTestHelper helper, ServerPlayer player) {
        Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(TELEPORTER.above()));
        helper.assertTrue(player.level() == helper.getLevel(), "Player is in the wrong dimension");
        helper.assertTrue(player.position().distanceTo(home) < 0.01, "Player is at " + player.position() + ", not " + home);
    }
}

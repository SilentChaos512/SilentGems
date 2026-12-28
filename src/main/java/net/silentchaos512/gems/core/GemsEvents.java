package net.silentchaos512.gems.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.silentchaos512.gems.GemsConfig;
import net.silentchaos512.gems.SilentGems;
import net.silentchaos512.gems.setup.GemsAttachmentTypes;
import net.silentchaos512.gems.setup.GemsItems;
import net.silentchaos512.gems.setup.GemsTags;

@EventBusSubscriber
public class GemsEvents {
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        handleCoffeeTimerTicks(event);
    }

    private static void handleCoffeeTimerTicks(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity livingEntity && livingEntity.level() instanceof ServerLevel level && isCoffeeProducer(livingEntity)) {
            int coffeeTimer = livingEntity.getData(GemsAttachmentTypes.COFFEE_TIMER);
            if (coffeeTimer >= GemsConfig.COMMON.featureRabbitsCoffeeDelay.get()) {
                spawnCoffeeAtEntity(level, livingEntity);
                livingEntity.setData(GemsAttachmentTypes.COFFEE_TIMER, 0);
            } else {
                livingEntity.setData(GemsAttachmentTypes.COFFEE_TIMER, coffeeTimer + 1);
            }
        }
    }

    private static boolean isCoffeeProducer(LivingEntity entity) {
        return entity.is(GemsTags.EntityTypes.COFFEE_PRODUCERS)
                && GemsConfig.COMMON_SPEC.isLoaded() && GemsConfig.COMMON.featureRabbitsProduceCoffee.get();
    }

    private static void spawnCoffeeAtEntity(ServerLevel level, LivingEntity livingEntity) {
        var itemEntity = livingEntity.spawnAtLocation(level, GemsItems.CUP_OF_COFFEE);
        if (itemEntity != null) {
            itemEntity.setDeltaMovement(
                    itemEntity.getDeltaMovement()
                            .add(
                                    (SilentGems.RANDOM.nextFloat() - SilentGems.RANDOM.nextFloat()) * 0.1F,
                                    SilentGems.RANDOM.nextFloat() * 0.05F,
                                    (SilentGems.RANDOM.nextFloat() - SilentGems.RANDOM.nextFloat()) * 0.1F
                            )
            );

            SoundEvents.FROGLIGHT.stepSound().ifPresent(sound -> level.playSound(
                    null,
                    livingEntity.position().x,
                    livingEntity.position().y,
                    livingEntity.position().z,
                    sound,
                    SoundSource.NEUTRAL,
                    1f,
                    1f
            ));
        }
    }
}

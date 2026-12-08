package net.purple_network.simplecities.zones.regions;

import net.minecraft.world.entity.LivingEntity;
import net.purple_network.simplecities.zones.ZoneType;

import java.util.List;
import java.util.function.Consumer;


public class RegionsConsumers {
    public static Consumer<List<LivingEntity>> antigrav() {
        return entities -> entities.forEach(RegionsConsumers::applyAntigravEffectForEntity);
    }

    public static Consumer<List<LivingEntity>> fullgrav() {
        return entities -> entities.forEach(RegionsConsumers::applyFullgravEffectForEntity);
    }

    public static Consumer<List<LivingEntity>> getConsumer(ZoneType type) {
        if (type == null) return antigrav();
        return switch (type) {
            case ANTIGRAV -> antigrav();
            case FULLGRAV -> fullgrav();
            default -> antigrav();
        };
    }

    public static Consumer<List<LivingEntity>> getConsumer(String type) {
        if (type == null || type.isBlank()) return antigrav();
        try {
            return getConsumer(ZoneType.valueOf(type.toUpperCase()));
        } catch (IllegalArgumentException e) {
            return antigrav();
        }
    }

    //ACTIONS >---------------------------------------------------------------------------------------------------------
    private static void applyAntigravEffectForEntity(LivingEntity entity) {
        long gameTime = entity.level().getGameTime();
        /*if (ZonesManager.LAST_ANTIGRAV_TICK_BY_ENTITY.getOrDefault(entity.getUUID(), -1L) != gameTime) {
            entity.setData(ModAttachments.ANTIGRAV_TICKS, entity.getData(ModAttachments.ANTIGRAV_TICKS) + 1);
            ZonesManager.LAST_ANTIGRAV_TICK_BY_ENTITY.put(entity.getUUID(), gameTime);
        }*/
    }

    private static void applyFullgravEffectForEntity(LivingEntity entity) {
        long gameTime = entity.level().getGameTime();
        /*if (ZonesManager.LAST_FULLGRAV_TICK_BY_ENTITY.getOrDefault(entity.getUUID(), -1L) != gameTime) {
            entity.setData(ModAttachments.FULLGRAV_TICKS, entity.getData(ModAttachments.FULLGRAV_TICKS) + 1);
            ZonesManager.LAST_FULLGRAV_TICK_BY_ENTITY.put(entity.getUUID(), gameTime);
        }*/
    }
}

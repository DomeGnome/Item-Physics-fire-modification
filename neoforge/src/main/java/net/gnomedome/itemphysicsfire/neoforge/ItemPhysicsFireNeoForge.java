package net.gnomedome.itemphysicsfire.neoforge;

import net.gnomedome.itemphysicsfire.ItemPhysicsFire;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * NeoForge entry point and event wiring. NeoForge hands the mod event bus and container to the
 * {@code @Mod} constructor; we use them to register the config and our game-event listener.
 */
@Mod(ItemPhysicsFire.MOD_ID)
public final class ItemPhysicsFireNeoForge {
    public ItemPhysicsFireNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        // Config: register the spec, then mirror values into the common holders on (re)load.
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modEventBus.addListener((ModConfigEvent.Loading event) -> Config.apply());
        modEventBus.addListener((ModConfigEvent.Reloading event) -> Config.apply());

        // Game events: EntityTickEvent fires for every entity each tick - filter to dropped items.
        NeoForge.EVENT_BUS.addListener(this::onEntityTick);

        ItemPhysicsFire.init();
    }

    private void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof ItemEntity item) {
            FireSpreadHandler.onItemEntityTick(item);
        }
    }
}

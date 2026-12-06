package com.tairitsutek.newgc.sound;

import com.tairitsutek.newgc.NewGalaxyMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 模组声音事件。 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, NewGalaxyMain.MODID);

    /** Galacticraft 新版火箭点火/发射循环音效。 */
    public static final DeferredHolder<SoundEvent, SoundEvent> ROCKET_IGNITE =
            SOUND_EVENTS.register("entity.rocket.ignite", () ->
                    SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    NewGalaxyMain.MODID, "entity.rocket.ignite")));

    private ModSounds() {
    }

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}

package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    private ModSounds() {}

    // Kart 4-Stroke (200cc / 270cc)
    public static final SoundEvent KART_4T_IDLE = register("kart_4t_idle");
    public static final SoundEvent KART_4T_MID = register("kart_4t_mid");
    public static final SoundEvent KART_4T_HIGH = register("kart_4t_high");

    // Kart 2-Stroke (Rotax / KZ Shifter)
    public static final SoundEvent KART_2T_IDLE = register("kart_2t_idle");
    public static final SoundEvent KART_2T_MID = register("kart_2t_mid");
    public static final SoundEvent KART_2T_HIGH = register("kart_2t_high");

    // Pitbike 4-Stroke (110cc - 190cc)
    public static final SoundEvent PITBIKE_4T_IDLE = register("pitbike_4t_idle");
    public static final SoundEvent PITBIKE_4T_MID = register("pitbike_4t_mid");
    public static final SoundEvent PITBIKE_4T_HIGH = register("pitbike_4t_high");

    // Pitbike 2-Stroke (85cc MX)
    public static final SoundEvent PITBIKE_2T_IDLE = register("pitbike_2t_idle");
    public static final SoundEvent PITBIKE_2T_MID = register("pitbike_2t_mid");
    public static final SoundEvent PITBIKE_2T_HIGH = register("pitbike_2t_high");

    // Shared Mechanical & Track Effects
    public static final SoundEvent ENGINE_START = register("engine_start");
    public static final SoundEvent EXHAUST_POP = register("exhaust_pop");
    public static final SoundEvent GEAR_SHIFT = register("gear_shift");
    public static final SoundEvent TIRE_SCREECH = register("tire_screech");
    public static final SoundEvent DIRT_SKID = register("dirt_skid");
    public static final SoundEvent BRAKE_SQUEAL = register("brake_squeal");
    public static final SoundEvent SUSPENSION_LAND = register("suspension_land");
    public static final SoundEvent CRASH_THUD = register("crash_thud");
    public static final SoundEvent WRENCH_TUNE = register("wrench_tune");
    public static final SoundEvent START_BEEP = register("start_beep");
    public static final SoundEvent START_GO = register("start_go");
    public static final SoundEvent LAP_COMPLETE = register("lap_complete");
    public static final SoundEvent BEST_LAP = register("best_lap");

    private static SoundEvent register(String name) {
        Identifier id = MiniRacerMod.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}
}

package com.miniracer.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Visual customization options: primary/secondary/rim RGB colors, race number,
 * optional LED headlights, underglow, and custom build name.
 */
public record VehicleAppearance(
        int primaryColor,
        int secondaryColor,
        int rimColor,
        int raceNumber,
        boolean headlightsEnabled,
        boolean underglowEnabled,
        String customName
) {
    public static final VehicleAppearance DEFAULT_KART = new VehicleAppearance(
            0xE62E2D, 0xF5F5F5, 0x202226, 7, true, false, "MiniRacer Kart"
    );
    public static final VehicleAppearance DEFAULT_PITBIKE = new VehicleAppearance(
            0xFF6B00, 0x1D2026, 0xC8CED6, 46, true, false, "MiniRacer Pitbike"
    );

    public static final Codec<VehicleAppearance> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("primary_color").forGetter(VehicleAppearance::primaryColor),
            Codec.INT.fieldOf("secondary_color").forGetter(VehicleAppearance::secondaryColor),
            Codec.INT.fieldOf("rim_color").forGetter(VehicleAppearance::rimColor),
            Codec.INT.fieldOf("race_number").forGetter(VehicleAppearance::raceNumber),
            Codec.BOOL.fieldOf("headlights_enabled").forGetter(VehicleAppearance::headlightsEnabled),
            Codec.BOOL.fieldOf("underglow_enabled").forGetter(VehicleAppearance::underglowEnabled),
            Codec.STRING.fieldOf("custom_name").forGetter(VehicleAppearance::customName)
    ).apply(inst, VehicleAppearance::new));

    public static final StreamCodec<ByteBuf, VehicleAppearance> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, VehicleAppearance::primaryColor,
            ByteBufCodecs.INT, VehicleAppearance::secondaryColor,
            ByteBufCodecs.INT, VehicleAppearance::rimColor,
            ByteBufCodecs.VAR_INT, VehicleAppearance::raceNumber,
            ByteBufCodecs.BOOL, VehicleAppearance::headlightsEnabled,
            ByteBufCodecs.BOOL, VehicleAppearance::underglowEnabled,
            ByteBufCodecs.STRING_UTF8, VehicleAppearance::customName,
            VehicleAppearance::new
    );

    public VehicleAppearance clamped() {
        String safeName = (customName == null || customName.isBlank()) ? "MiniRacer" : customName.substring(0, Math.min(customName.length(), 32));
        return new VehicleAppearance(
                primaryColor & 0xFFFFFF,
                secondaryColor & 0xFFFFFF,
                rimColor & 0xFFFFFF,
                Math.clamp(raceNumber, 0, 99),
                headlightsEnabled,
                underglowEnabled,
                safeName
        );
    }

    public VehicleAppearance withPrimaryColor(int c) { return new VehicleAppearance(c, secondaryColor, rimColor, raceNumber, headlightsEnabled, underglowEnabled, customName).clamped(); }
    public VehicleAppearance withSecondaryColor(int c) { return new VehicleAppearance(primaryColor, c, rimColor, raceNumber, headlightsEnabled, underglowEnabled, customName).clamped(); }
    public VehicleAppearance withRimColor(int c) { return new VehicleAppearance(primaryColor, secondaryColor, c, raceNumber, headlightsEnabled, underglowEnabled, customName).clamped(); }
    public VehicleAppearance withRaceNumber(int n) { return new VehicleAppearance(primaryColor, secondaryColor, rimColor, n, headlightsEnabled, underglowEnabled, customName).clamped(); }
    public VehicleAppearance withHeadlightsEnabled(boolean b) { return new VehicleAppearance(primaryColor, secondaryColor, rimColor, raceNumber, b, underglowEnabled, customName); }
    public VehicleAppearance withUnderglowEnabled(boolean b) { return new VehicleAppearance(primaryColor, secondaryColor, rimColor, raceNumber, headlightsEnabled, b, customName); }
    public VehicleAppearance withCustomName(String s) { return new VehicleAppearance(primaryColor, secondaryColor, rimColor, raceNumber, headlightsEnabled, underglowEnabled, s).clamped(); }
}

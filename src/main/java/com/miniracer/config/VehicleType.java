package com.miniracer.config;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

public enum VehicleType implements StringRepresentable {
    KART("kart", "Kart"),
    PITBIKE("pitbike", "Pitbike");

    public static final Codec<VehicleType> CODEC = StringRepresentable.fromEnum(VehicleType::values);
    public static final StreamCodec<ByteBuf, VehicleType> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.clamp(i, 0, values().length - 1)], VehicleType::ordinal);

    private final String serializedName;
    private final String displayName;

    VehicleType(String serializedName, String displayName) {
        this.serializedName = serializedName;
        this.displayName = displayName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public String displayName() {
        return displayName;
    }
}

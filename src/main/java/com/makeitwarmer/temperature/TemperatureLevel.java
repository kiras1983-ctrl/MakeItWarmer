package com.makeitwarmer.temperature;

import com.makeitwarmer.MakeItWarmerMod;
import net.minecraft.resources.ResourceLocation;

public enum TemperatureLevel {
    COLD(0, "temp_cold"),
    COOL(1, "temp_cool"),
    MODERATE(2, "temp_moderate"),
    HOT(3, "temp_hot"),
    VERY_HOT(4, "temp_very_hot");

    private final int id;
    private final ResourceLocation texture;

    TemperatureLevel(int id, String textureName) {
        this.id = id;
        this.texture = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/" + textureName + ".png");
    }

    public int getId() {
        return id;
    }

    public ResourceLocation getTexture() {
        return texture;
    }

    public static TemperatureLevel fromId(int id) {
        for (TemperatureLevel level : values()) {
            if (level.id == id) return level;
        }
        return MODERATE;
    }

    public static TemperatureLevel fromTemperatureValue(float temp) {
        if (temp < -0.6F) return COLD;
        if (temp < -0.2F) return COOL;
        if (temp <= 0.35F) return MODERATE;
        if (temp <= 0.85F) return HOT;
        return VERY_HOT;
    }
}

package com.makeitwarmer.client;

import com.makeitwarmer.temperature.TemperatureLevel;

public class ClientTemperatureData {
    private static float temperature = 0.0F;
    private static TemperatureLevel level = TemperatureLevel.MODERATE;

    public static void set(float temp, int levelId) {
        temperature = temp;
        level = TemperatureLevel.fromId(levelId);
    }

    public static float getTemperature() {
        return temperature;
    }

    public static TemperatureLevel getLevel() {
        return level;
    }
}

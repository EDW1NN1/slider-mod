package com.edw1nn1.slider;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Настройки мода: config/slidermod.json */
public final class SliderConfig {
    /** Камера сама медленно облетает персонажа во время слайда. */
    public boolean cameraAutoRotate = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SliderConfig instance;

    public static SliderConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("slidermod.json");
    }

    private static SliderConfig load() {
        SliderConfig cfg = null;
        try {
            Path p = path();
            if (Files.exists(p)) cfg = GSON.fromJson(Files.readString(p), SliderConfig.class);
        } catch (Exception e) {
            cfg = null;
        }
        if (cfg == null) cfg = new SliderConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (Exception ignored) {
        }
    }
}

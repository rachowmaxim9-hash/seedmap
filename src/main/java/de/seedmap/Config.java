package de.seedmap;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("seedmap.json");

    Map<String, Long> seeds = new HashMap<>();      // pro Server
    Set<Feature> show = new HashSet<>(List.of(Feature.END_CITY));
    Set<Feature> waypoints = new HashSet<>(List.of(Feature.END_CITY));
    Set<String> visited = new HashSet<>();
    int waypointRadius = 1000;
    int visitRadius = 50;
    boolean minimap = true;

    static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) { e.printStackTrace(); }
        return new Config();
    }

    void save() {
        try { Files.writeString(FILE, new Gson().toJson(this)); }
        catch (IOException e) { e.printStackTrace(); }
    }
}

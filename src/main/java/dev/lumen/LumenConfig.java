package dev.lumen;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class LumenConfig {
    public enum Priority { DISTANCE, HEALTH, ANGLE }

    public boolean enabled = false;
    public Mode mode = Mode.LEGIT;
    public double range = 3.0;
    public int fov = 90;
    public double cooldown = 0.95;
    public int rotSpeed = 18;
    public boolean rotate = true;
    public boolean jitter = true;
    public int maxTargets = 1;
    public boolean throughWalls = false;
    public int randomDelay = 2;
    public boolean players = true, hostiles = true, animals = false, invisible = false;
    public Priority priority = Priority.DISTANCE;
    public boolean messages = true;
    public List<String> friends = new ArrayList<>();

    private static LumenConfig instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("lumenutils.json"); }

    public static LumenConfig get() { if (instance == null) load(); return instance; }

    public static void load() {
        try {
            if (Files.exists(file())) instance = GSON.fromJson(Files.readString(file()), LumenConfig.class);
        } catch (Exception e) { e.printStackTrace(); }
        if (instance == null) instance = new LumenConfig();
        if (instance.friends == null) instance.friends = new ArrayList<>();
    }

    private static String lastSaved = "";

    public static void save() {
        String json = GSON.toJson(get());
        if (json.equals(lastSaved)) return;
        try { Files.writeString(file(), json); lastSaved = json; } catch (Exception e) { e.printStackTrace(); }
    }

    public boolean isFriend(String name) {
        for (String f : friends) if (f.equalsIgnoreCase(name)) return true;
        return false;
    }
}

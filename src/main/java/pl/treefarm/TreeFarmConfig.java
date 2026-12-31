package pl.treefarm;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Files;
import java.nio.file.Path;

public class TreeFarmConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static TreeFarmConfig INSTANCE = new TreeFarmConfig();

    /** x, y, z albo null */
    public int[] chest;      // skrzynka - skad brac bone meal (i sadzonki)
    public int[] dispenser;  // dispenser - gdzie wkladac bone meal
    public int[] trigger;    // przycisk / dzwignia przy dispenserze (opcjonalnie)

    public boolean plant = true;
    public boolean chop = true;
    public int boneMealCarry = 64; // ile bone mealu bot ma brac ze skrzynki naraz

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("treefarm.json");
    }

    public static BlockPos toPos(int[] a) {
        if (a == null || a.length < 3) return null;
        return new BlockPos(a[0], a[1], a[2]);
    }

    public static int[] fromPos(BlockPos p) {
        return new int[]{p.getX(), p.getY(), p.getZ()};
    }

    public static String fmt(int[] a) {
        if (a == null || a.length < 3) return "nie ustawiono";
        return a[0] + " " + a[1] + " " + a[2];
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                TreeFarmConfig c = GSON.fromJson(Files.readString(f), TreeFarmConfig.class);
                if (c != null) INSTANCE = c;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

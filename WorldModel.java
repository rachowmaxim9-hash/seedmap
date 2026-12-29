package de.seedmap;

import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;

/** Computes one dimension from the seed. */
final class WorldModel {
    static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "seedmap-worker");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static HolderLookup.Provider vanilla;
    private static final Map<String, WorldModel> CACHE = new HashMap<>();

    final long seed;
    final String dim;
    private volatile boolean ready;
    private RandomState random;
    private BiomeSource source;
    private NoiseBasedChunkGenerator endGenerator;
    private Registry<Biome> clientBiomes;
    private final Map<String, Optional<int[]>> structures = new ConcurrentHashMap<>();
    private final Set<String> pending = ConcurrentHashMap.newKeySet();

    static void reset() { CACHE.clear(); }

    static WorldModel get(long seed, String dim) {
        return CACHE.computeIfAbsent(seed + "|" + dim, k -> new WorldModel(seed, dim));
    }

    private WorldModel(long seed, String dim) {
        this.seed = seed;
        this.dim = dim;
        clientBiomes = Minecraft.getInstance().level.registryAccess().lookupOrThrow(Registries.BIOME);
        POOL.submit(() -> {
            try { init(); ready = true; }
            catch (Exception e) { e.printStackTrace(); }
        });
    }

    private static synchronized HolderLookup.Provider vanilla() {
        if (vanilla == null) vanilla = VanillaRegistries.createLookup();
        return vanilla;
    }

    private void init() {
        HolderLookup.Provider p = vanilla();
        var params = p.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);
        ResourceKey<NoiseGeneratorSettings> key;
        if (dim.equals("the_end")) {
            key = NoiseGeneratorSettings.END;
            source = TheEndBiomeSource.create(p.lookupOrThrow(Registries.BIOME));
            endGenerator = new NoiseBasedChunkGenerator(source, p.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key));
        } else {
            boolean nether = dim.equals("the_nether");
            key = nether ? NoiseGeneratorSettings.NETHER : NoiseGeneratorSettings.OVERWORLD;
            source = MultiNoiseBiomeSource.createFromPreset(params.getOrThrow(
                    nether ? MultiNoiseBiomeSourceParameterLists.NETHER : MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        }
        random = RandomState.create(p, key, seed);
    }

    boolean ready() { return ready; }

    private ResourceKey<Biome> biome(int x, int y, int z) {
        Holder<Biome> h = source.getNoiseBiome(x >> 2, y >> 2, z >> 2, random.sampler());
        return h.unwrapKey().orElseThrow();
    }

    private int endHeight(int x, int z) {
        return endGenerator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, LevelHeightAccessor.create(0, 256), random);
    }

    /** ARGB pixels for one tile; runs on a worker thread. */
    int[] tile(int tx, int tz, int size, int bpp) {
        int[] px = new int[size * size];
        boolean end = dim.equals("the_end");
        for (int z = 0; z < size; z++) for (int x = 0; x < size; x++) {
            int bx = (tx * size + x) * bpp, bz = (tz * size + z) * bpp;
            if (end) {
                // Compute height only for every 2nd pixel (saves time)
                if ((x & 1) == 1) px[z * size + x] = px[z * size + x - 1];
                else if ((z & 1) == 1) px[z * size + x] = px[(z - 1) * size + x];
                else px[z * size + x] = endHeight(bx, bz) > 0 ? 0xFFDDDFA5 : 0xFF100B1C;
            } else {
                px[z * size + x] = color(biome(bx, 64, bz).identifier().getPath());
            }
        }
        return px;
    }

    private static int color(String b) {
        if (b.contains("deep") && b.contains("ocean")) return 0xFF000050;
        if (b.contains("ocean")) return b.contains("frozen") ? 0xFF7070D6 : 0xFF000090;
        if (b.contains("river")) return 0xFF2040FF;
        return switch (b) {
            case "plains" -> 0xFF8DB360;
            case "sunflower_plains" -> 0xFFB5DB88;
            case "desert" -> 0xFFFA9418;
            case "forest", "flower_forest" -> 0xFF056621;
            case "birch_forest", "old_growth_birch_forest" -> 0xFF307444;
            case "dark_forest", "pale_garden" -> 0xFF40511A;
            case "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga" -> 0xFF0B6659;
            case "snowy_taiga", "grove" -> 0xFF31554A;
            case "swamp", "mangrove_swamp" -> 0xFF07A077;
            case "jungle", "bamboo_jungle", "sparse_jungle" -> 0xFF537B09;
            case "savanna", "savanna_plateau", "windswept_savanna" -> 0xFFBDB25F;
            case "badlands", "eroded_badlands", "wooded_badlands" -> 0xFFD94515;
            case "beach", "snowy_beach" -> 0xFFFADE55;
            case "snowy_plains", "ice_spikes", "snowy_slopes", "frozen_peaks" -> 0xFFEEEEEE;
            case "jagged_peaks", "stony_peaks", "stony_shore" -> 0xFF999999;
            case "meadow", "cherry_grove" -> 0xFF60A445;
            case "mushroom_fields" -> 0xFFFF00FF;
            case "nether_wastes" -> 0xFF723232;
            case "crimson_forest" -> 0xFF981A11;
            case "warped_forest" -> 0xFF49907B;
            case "soul_sand_valley" -> 0xFF5E3830;
            case "basalt_deltas" -> 0xFF403636;
            default -> 0xFF606060;
        };
    }

    /** Known structures in the rectangle; missing ones are computed in the background. */
    List<int[]> find(Feature f, int minX, int minZ, int maxX, int maxZ) {
        List<int[]> out = new ArrayList<>();
        if (!ready) return out;
        int size = f.spacing * 16;
        for (int rx = Math.floorDiv(minX, size); rx <= Math.floorDiv(maxX, size); rx++)
            for (int rz = Math.floorDiv(minZ, size); rz <= Math.floorDiv(maxZ, size); rz++) {
                String key = f.name() + ":" + rx + ":" + rz;
                Optional<int[]> hit = structures.get(key);
                if (hit == null) {
                    final int x = rx, z = rz;
                    if (pending.add(key)) POOL.submit(() -> {
                        try { structures.put(key, locate(f, x, z)); }
                        catch (Exception e) { e.printStackTrace(); structures.put(key, Optional.empty()); }
                    });
                } else if (hit.isPresent()) {
                    int[] p = hit.get();
                    if (p[0] >= minX && p[0] <= maxX && p[1] >= minZ && p[1] <= maxZ) out.add(p);
                }
            }
        return out;
    }

    private boolean biomeOk(Feature f, int x, int z) {
        if (f.biomes.isEmpty()) return true;
        var holder = clientBiomes.get(biome(x, f.sampleY, z));
        return holder.isPresent() && f.biomes.stream().anyMatch(holder.get()::is);
    }

    private Optional<int[]> locate(Feature f, int rx, int rz) {
        int[] c = Placement.candidate(seed, rx, rz, f.spacing, f.separation, f.salt, f.triangular);
        int cx = c[0], cz = c[1], x = cx * 16 + 8, z = cz * 16 + 8;

        if (f == Feature.FORTRESS || f == Feature.BASTION) {
            // Fortress (weight 2) and bastion (3) share the same spots
            boolean bastion = Placement.largeFeature(seed, cx, cz).nextInt(5) >= 2 && biomeOk(Feature.BASTION, x, z);
            if (bastion != (f == Feature.BASTION)) return Optional.empty();
        }
        if (f == Feature.OUTPOST && (!Placement.outpostRoll(seed, cx, cz) || nearVillage(cx, cz))) return Optional.empty();
        if (!biomeOk(f, x, z)) return Optional.empty();
        if (f.isEndCity() && !endCityHeightOk(cx, cz)) return Optional.empty();
        if (f == Feature.END_CITY_SHIP || f == Feature.END_CITY_NO_SHIP) {
            boolean ship = EndCityShip.hasShip(seed, cx, cz, EndCitySizes.get());
            if (ship != (f == Feature.END_CITY_SHIP)) return Optional.empty();
        }
        return Optional.of(new int[] { x, z });
    }

    private boolean nearVillage(int cx, int cz) {
        Feature v = Feature.VILLAGE;
        for (int rx = Math.floorDiv(cx - 10, v.spacing); rx <= Math.floorDiv(cx + 10, v.spacing); rx++)
            for (int rz = Math.floorDiv(cz - 10, v.spacing); rz <= Math.floorDiv(cz + 10, v.spacing); rz++) {
                int[] p = Placement.candidate(seed, rx, rz, v.spacing, v.separation, v.salt, false);
                if (Math.abs(p[0] - cx) <= 10 && Math.abs(p[1] - cz) <= 10) return true;
            }
        return false;
    }

    /** End Cities only generate if the ground is at Y=60 or higher. */
    private boolean endCityHeightOk(int cx, int cz) {
        int rotation = Placement.largeFeature(seed, cx, cz).nextInt(4);
        int dx = rotation == 1 || rotation == 2 ? -5 : 5;
        int dz = rotation >= 2 ? -5 : 5;
        int x = cx * 16 + 7, z = cz * 16 + 7;
        int y = Math.min(Math.min(endHeight(x, z), endHeight(x, z + dz)),
                Math.min(endHeight(x + dx, z), endHeight(x + dx, z + dz)));
        return y >= 60;
    }
}

package de.seedmap;

import java.util.List;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;

enum Feature {
    END_CITY("End City", "the_end", Items.END_ROD, 20, 11, 10387313, true, 64, List.of(BiomeTags.HAS_END_CITY)),
    END_CITY_SHIP("End City with Ship", "the_end", Items.ELYTRA, 20, 11, 10387313, true, 64, List.of(BiomeTags.HAS_END_CITY)),
    END_CITY_NO_SHIP("End City without Ship", "the_end", Items.PURPUR_BLOCK, 20, 11, 10387313, true, 64, List.of(BiomeTags.HAS_END_CITY)),

    FORTRESS("Nether Fortress", "the_nether", Items.BLAZE_ROD, 27, 4, 30084232, false, 64, List.of(BiomeTags.HAS_NETHER_FORTRESS)),
    BASTION("Bastion Remnant", "the_nether", Items.GILDED_BLACKSTONE, 27, 4, 30084232, false, 33, List.of(BiomeTags.HAS_BASTION_REMNANT)),
    NETHER_PORTAL_RUIN("Ruined Portal", "the_nether", Items.CRYING_OBSIDIAN, 40, 15, 34222645, false, 64, List.of()),

    VILLAGE("Village", "overworld", Items.BELL, 34, 8, 10387312, false, 64, List.of(BiomeTags.HAS_VILLAGE_PLAINS,
            BiomeTags.HAS_VILLAGE_DESERT, BiomeTags.HAS_VILLAGE_SAVANNA, BiomeTags.HAS_VILLAGE_SNOWY, BiomeTags.HAS_VILLAGE_TAIGA)),
    DESERT_PYRAMID("Desert Pyramid", "overworld", Items.CHISELED_SANDSTONE, 32, 8, 14357617, false, 64, List.of(BiomeTags.HAS_DESERT_PYRAMID)),
    IGLOO("Igloo", "overworld", Items.SNOW_BLOCK, 32, 8, 14357618, false, 64, List.of(BiomeTags.HAS_IGLOO)),
    JUNGLE_TEMPLE("Jungle Temple", "overworld", Items.MOSSY_COBBLESTONE, 32, 8, 14357619, false, 64, List.of(BiomeTags.HAS_JUNGLE_TEMPLE)),
    SWAMP_HUT("Swamp Hut", "overworld", Items.CAULDRON, 32, 8, 14357620, false, 64, List.of(BiomeTags.HAS_SWAMP_HUT)),
    OUTPOST("Pillager Outpost", "overworld", Items.CROSSBOW, 32, 8, 165745296, false, 64, List.of(BiomeTags.HAS_PILLAGER_OUTPOST)),
    MONUMENT("Ocean Monument", "overworld", Items.PRISMARINE, 32, 5, 10387313, true, 40, List.of(BiomeTags.HAS_OCEAN_MONUMENT)),
    MANSION("Woodland Mansion", "overworld", Items.TOTEM_OF_UNDYING, 80, 20, 10387319, true, 64, List.of(BiomeTags.HAS_WOODLAND_MANSION)),
    SHIPWRECK("Shipwreck", "overworld", Items.OAK_BOAT, 24, 4, 165745295, false, 64, List.of(BiomeTags.HAS_SHIPWRECK, BiomeTags.HAS_SHIPWRECK_BEACHED)),
    OCEAN_RUIN("Ocean Ruin", "overworld", Items.SEA_LANTERN, 20, 8, 14357621, false, 40, List.of(BiomeTags.HAS_OCEAN_RUIN_COLD, BiomeTags.HAS_OCEAN_RUIN_WARM)),
    ANCIENT_CITY("Ancient City", "overworld", Items.SCULK_CATALYST, 24, 8, 20083232, false, -51, List.of(BiomeTags.HAS_ANCIENT_CITY)),
    TRAIL_RUINS("Trail Ruins", "overworld", Items.BRUSH, 34, 8, 83469867, false, 64, List.of(BiomeTags.HAS_TRAIL_RUINS)),
    TRIAL_CHAMBERS("Trial Chambers", "overworld", Items.TRIAL_KEY, 34, 12, 94251327, false, -20, List.of(BiomeTags.HAS_TRIAL_CHAMBERS)),
    PORTAL_RUIN("Ruined Portal", "overworld", Items.CRYING_OBSIDIAN, 40, 15, 34222645, false, 64, List.of());

    final String label, dim;
    final Item icon;
    final int spacing, separation, salt, sampleY;
    final boolean triangular;
    final List<TagKey<Biome>> biomes;

    Feature(String label, String dim, Item icon, int spacing, int separation, int salt, boolean triangular, int sampleY, List<TagKey<Biome>> biomes) {
        this.label = label; this.dim = dim; this.icon = icon; this.spacing = spacing; this.separation = separation;
        this.salt = salt; this.triangular = triangular; this.sampleY = sampleY; this.biomes = biomes;
    }

    boolean isEndCity() { return this == END_CITY || this == END_CITY_SHIP || this == END_CITY_NO_SHIP; }
}

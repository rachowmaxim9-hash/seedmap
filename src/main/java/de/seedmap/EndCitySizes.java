package de.seedmap;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

/** Reads the sizes of the End City pieces directly from the Minecraft jar. */
final class EndCitySizes {
    private static Map<String, int[]> sizes;

    static synchronized Map<String, int[]> get() {
        if (sizes != null) return sizes;
        Map<String, int[]> result = new HashMap<>();
        for (String name : EndCityShip.PARTS) {
            String path = "/data/minecraft/structure/end_city/" + name + ".nbt";
            try (InputStream in = Minecraft.class.getResourceAsStream(path)) {
                if (in == null) throw new IllegalStateException("Missing: " + path);
                ListTag size = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()).getListOrEmpty("size");
                if (size.size() != 3) throw new IllegalStateException("No size: " + path);
                result.put(name, new int[] { size.getIntOr(0, 0), size.getIntOr(1, 0), size.getIntOr(2, 0) });
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        return sizes = result;
    }
}

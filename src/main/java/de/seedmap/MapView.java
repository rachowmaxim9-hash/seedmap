package de.seedmap;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Zeichnet Karte und Symbole; fuer Grosskarte und Minimap gleich. */
final class MapView {
    private static final int SIZE = 64;
    private static final Map<String, ResourceLocation> TILES = new LinkedHashMap<>(128, 0.75f, true);
    private static final Set<String> LOADING = new HashSet<>();
    private static int counter, generation;

    static void clear() {
        TILES.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        TILES.clear();
        LOADING.clear();
        generation++;
    }

    /** scale = Bildschirmpixel pro Block. */
    static void draw(GuiGraphics g, WorldModel m, int left, int top, int w, int h, double centerX, double centerZ, double scale) {
        g.enableScissor(left, top, left + w, top + h);
        g.fill(left, top, left + w, top + h, 0xFF202020);
        int bpp = 2;
        while (bpp < 64 && bpp * 2 <= 1 / scale) bpp *= 2;
        int blocks = SIZE * bpp;
        double minX = centerX - w / 2.0 / scale, minZ = centerZ - h / 2.0 / scale;
        double maxX = centerX + w / 2.0 / scale, maxZ = centerZ + h / 2.0 / scale;
        if (m.ready()) {
            for (int tx = (int) Math.floor(minX / blocks); tx <= (int) Math.floor(maxX / blocks); tx++)
                for (int tz = (int) Math.floor(minZ / blocks); tz <= (int) Math.floor(maxZ / blocks); tz++) {
                    ResourceLocation id = tile(m, tx, tz, bpp);
                    if (id == null) continue;
                    g.pose().pushMatrix();
                    g.pose().translate((float) (left + (tx * (double) blocks - minX) * scale), (float) (top + (tz * (double) blocks - minZ) * scale));
                    float s = (float) (bpp * scale);
                    g.pose().scale(s, s);
                    g.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, SIZE, SIZE, SIZE, SIZE);
                    g.pose().popMatrix();
                }
        } else {
            g.drawString(Minecraft.getInstance().font, "Lade ...", left + 4, top + 4, 0xFFFFFFFF);
        }
        for (Feature f : Feature.values()) {
            if (!f.dim.equals(m.dim) || !SeedMapMod.config.show.contains(f)) continue;
            ItemStack icon = new ItemStack(f.icon);
            for (int[] p : m.find(f, (int) minX, (int) minZ, (int) maxX, (int) maxZ))
                g.renderItem(icon, (int) (left + (p[0] - minX) * scale) - 8, (int) (top + (p[1] - minZ) * scale) - 8);
        }
        g.disableScissor();
    }

    private static ResourceLocation tile(WorldModel m, int tx, int tz, int bpp) {
        String key = m.seed + m.dim + bpp + ":" + tx + ":" + tz;
        ResourceLocation id = TILES.get(key);
        if (id != null || LOADING.size() >= 8 || !LOADING.add(key)) return id;
        int gen = generation;
        WorldModel.POOL.submit(() -> {
            int[] px = m.tile(tx, tz, SIZE, bpp);
            Minecraft.getInstance().execute(() -> {
                if (gen != generation) return;
                NativeImage img = new NativeImage(SIZE, SIZE, false);
                for (int i = 0; i < px.length; i++) img.setPixel(i % SIZE, i / SIZE, px[i]);
                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath("seedmap", "tile/" + counter++);
                Minecraft.getInstance().getTextureManager().register(loc, new DynamicTexture(loc::toString, img));
                TILES.put(key, loc);
                LOADING.remove(key);
                if (TILES.size() > 600) {
                    var it = TILES.values().iterator();
                    Minecraft.getInstance().getTextureManager().release(it.next());
                    it.remove();
                }
            });
        });
        return null;
    }
}

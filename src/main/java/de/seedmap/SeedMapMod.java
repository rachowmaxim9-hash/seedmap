package de.seedmap;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class SeedMapMod implements ClientModInitializer {
    static Config config;
    static KeyMapping openKey;
    private static List<Waypoint> waypoints = List.of();
    private static int ticks;

    record Waypoint(Feature feature, int x, int z, double distance, boolean nearest) {}

    @Override
    public void onInitializeClient() {
        config = Config.load();
        var category = KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("seedmap", "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.seedmap.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, category));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            waypoints = List.of();
            WorldModel.reset();
            MapView.clear();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick())
                if (mc.level != null && mc.screen == null) mc.setScreen(new MapScreen());
            if (++ticks % 10 == 0) updateWaypoints(mc);
        });
        HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("seedmap", "hud"), (g, delta) -> hud(g));
    }

    static String serverKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null)
            return "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName();
        return mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "unbekannt";
    }

    /** Singleplayer: Seed automatisch. Server: selbst eingegeben (sonst null). */
    static Long seed() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null)
            return mc.getSingleplayerServer().getWorldData().worldGenOptions().seed();
        return config.seeds.get(serverKey());
    }

    static String playerDim() {
        return Minecraft.getInstance().level.dimension().location().getPath();
    }

    private static void updateWaypoints(Minecraft mc) {
        if (mc.level == null || mc.player == null || seed() == null) { waypoints = List.of(); return; }
        String dim = playerDim();
        if (!dim.equals("overworld") && !dim.equals("the_nether") && !dim.equals("the_end")) { waypoints = List.of(); return; }
        WorldModel model = WorldModel.get(seed(), dim);
        double px = mc.player.getX(), pz = mc.player.getZ();
        int r = config.waypointRadius;
        List<Waypoint> result = new ArrayList<>();
        boolean changed = false;
        for (Feature f : Feature.values()) {
            if (!f.dim.equals(dim) || !config.waypoints.contains(f)) continue;
            List<Waypoint> found = new ArrayList<>();
            for (int[] p : model.find(f, (int) px - r, (int) pz - r, (int) px + r, (int) pz + r)) {
                double d = Math.hypot(p[0] - px, p[1] - pz);
                String id = serverKey() + "|" + model.seed + "|" + f + "|" + p[0] + "|" + p[1];
                if (d <= config.visitRadius) changed |= config.visited.add(id);
                if (d <= r && !config.visited.contains(id)) found.add(new Waypoint(f, p[0], p[1], d, false));
            }
            found.sort(Comparator.comparingDouble(Waypoint::distance));
            for (int i = 0; i < found.size(); i++) {
                Waypoint w = found.get(i);
                result.add(new Waypoint(f, w.x, w.z, w.distance, i == 0));
            }
        }
        if (changed) config.save();
        waypoints = result;
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen instanceof MapScreen) return;
        drawWaypoints(g, mc);
        if (!config.minimap || seed() == null || mc.getDebugOverlay().showDebugScreen()) return;
        String dim = playerDim();
        if (!dim.equals("overworld") && !dim.equals("the_nether") && !dim.equals("the_end")) return;
        int size = 110, left = g.guiWidth() - size - 6, top = 6;
        g.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF000000);
        MapView.draw(g, WorldModel.get(seed(), dim), left, top, size, size, mc.player.getX(), mc.player.getZ(), 0.25);
        drawArrow(g, left + size / 2f, top + size / 2f, mc.player.getYRot());
        String pos = (int) mc.player.getX() + " / " + (int) mc.player.getZ();
        g.drawCenteredString(mc.font, pos, left + size / 2, top + size + 4, 0xFFFFFFFF);
    }

    static void drawArrow(GuiGraphics g, float x, float y, float yaw) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate((float) Math.toRadians(yaw + 180));
        for (int i = 0; i < 8; i++) g.fill(-i / 2 - 1, i - 5, i / 2 + 1, i - 4, 0xFFFFFFFF);
        g.pose().popMatrix();
    }

    /** Projiziert die Wegpunkte selbst auf den Bildschirm. */
    private static void drawWaypoints(GuiGraphics g, Minecraft mc) {
        Camera cam = mc.gameRenderer.getMainCamera();
        double yaw = Math.toRadians(cam.getYRot()), pitch = Math.toRadians(cam.getXRot());
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        for (Waypoint w : waypoints) {
            Vec3 d = new Vec3(w.x - cam.getPosition().x, 0, w.z - cam.getPosition().z);
            double depth = d.dot(forward);
            if (depth < 0.1) continue;
            int x = (int) (g.guiWidth() / 2.0 + d.dot(right) / depth * focal);
            int y = (int) (g.guiHeight() / 2.0 - d.dot(up) / depth * focal);
            if (x < 0 || y < 0 || x > g.guiWidth() || y > g.guiHeight()) continue;
            int color = w.nearest ? 0xFF33FF55 : 0xFFFF4040;
            g.fill(x - 3, y - 3, x + 3, y + 3, color);
            g.drawCenteredString(mc.font, w.feature.label + " " + (int) w.distance + "m", x, y - 14, color);
        }
    }
}

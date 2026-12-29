package de.seedmap;

import java.util.regex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class MapScreen extends Screen {
    private static final int PANEL = 170;
    private String dim;
    private double centerX, centerZ, scale = 0.125;
    private int page;

    MapScreen() {
        super(Component.literal("SeedMap"));
    }

    @Override
    protected void init() {
        if (dim == null) {
            dim = SeedMapMod.playerDim();
            if (!dim.equals("the_nether") && !dim.equals("the_end")) dim = "overworld";
            centerX = minecraft.player.getX();
            centerZ = minecraft.player.getZ();
        }
        Config c = SeedMapMod.config;
        button(4, 4, 52, "Overworld", () -> switchDim("overworld"));
        button(58, 4, 52, "Nether", () -> switchDim("the_nether"));
        button(112, 4, 52, "End", () -> switchDim("the_end"));

        if (minecraft.getSingleplayerServer() == null) {
            EditBox seed = new EditBox(font, 5, 27, 158, 16, Component.literal("Seed"));
            seed.setMaxLength(400);
            seed.setHint(Component.literal("Seed or Chunkbase link"));
            if (SeedMapMod.seed() != null) seed.setValue(Long.toString(SeedMapMod.seed()));
            seed.setResponder(text -> {
                Matcher m = Pattern.compile("(?:seed=|^\\s*)(-?\\d+)").matcher(text);
                if (!m.find()) return;
                try { c.seeds.put(SeedMapMod.serverKey(), Long.parseLong(m.group(1))); c.save(); }
                catch (NumberFormatException ignored) { }
            });
            addRenderableWidget(seed);
        }

        var list = java.util.Arrays.stream(Feature.values()).filter(f -> f.dim.equals(dim)).toList();
        int rows = Math.max(1, (height - 154) / 20);
        int pages = (list.size() + rows - 1) / rows;
        page %= pages;
        int y = 58;
        for (Feature f : list.subList(page * rows, Math.min(list.size(), (page + 1) * rows))) {
            button(4, y, 128, (c.show.contains(f) ? "§a✔ " : "§7✘ ") + f.label, () -> toggle(c.show, f));
            button(134, y, 30, c.waypoints.contains(f) ? "§aWP" : "§7WP", () -> toggle(c.waypoints, f));
            y += 20;
        }
        if (pages > 1) button(4, height - 92, 160, "More (" + (page + 1) + "/" + pages + ")", () -> { page++; rebuildWidgets(); });
        button(4, height - 70, 160, "Waypoint radius: " + c.waypointRadius, () -> {
            c.waypointRadius = c.waypointRadius >= 5000 ? 500 : c.waypointRadius + 500; changed(); });
        button(4, height - 48, 160, "Visited within: " + c.visitRadius + " blocks", () -> {
            c.visitRadius = c.visitRadius >= 100 ? 20 : c.visitRadius + 10; changed(); });
        button(4, height - 26, 78, "Minimap " + (c.minimap ? "on" : "off"), () -> { c.minimap = !c.minimap; changed(); });
        button(86, height - 26, 78, "Reset WP", () -> { c.visited.clear(); changed(); });
    }

    private void button(int x, int y, int w, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 18).build());
    }

    private void switchDim(String d) {
        dim = d;
        page = 0;
        boolean here = d.equals(SeedMapMod.playerDim());
        centerX = here ? minecraft.player.getX() : 0;
        centerZ = here ? minecraft.player.getZ() : 0;
        rebuildWidgets();
    }

    private <T> void toggle(java.util.Set<T> set, T value) {
        if (!set.remove(value)) {
            set.add(value);
            // "End City" (all) and "with/without Ship" exclude each other to avoid duplicate icons
            if (value == Feature.END_CITY) { set.remove(Feature.END_CITY_SHIP); set.remove(Feature.END_CITY_NO_SHIP); }
            else if (value == Feature.END_CITY_SHIP || value == Feature.END_CITY_NO_SHIP) set.remove(Feature.END_CITY);
        }
        changed();
    }

    private void changed() {
        SeedMapMod.config.save();
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int w = width - PANEL;
        g.fill(0, 0, PANEL, height, 0xF0101010);
        Long seed = SeedMapMod.seed();
        if (seed == null) {
            g.fill(PANEL, 0, width, height, 0xFF202020);
            g.drawCenteredString(font, "Enter the seed on the left", PANEL + w / 2, height / 2, 0xFFFFFFFF);
        } else {
            MapView.draw(g, WorldModel.get(seed, dim), PANEL, 0, w, height, centerX, centerZ, scale);
            if (dim.equals(SeedMapMod.playerDim())) {
                double x = PANEL + w / 2.0 + (minecraft.player.getX() - centerX) * scale;
                double y = height / 2.0 + (minecraft.player.getZ() - centerZ) * scale;
                if (x > PANEL) SeedMapMod.drawArrow(g, (float) x, (float) y, minecraft.player.getYRot());
            }
            if (mouseX >= PANEL) {
                int bx = (int) (centerX + (mouseX - PANEL - w / 2.0) / scale);
                int bz = (int) (centerZ + (mouseY - height / 2.0) / scale);
                g.drawString(font, "X " + bx + "  Z " + bz, PANEL + 6, height - 12, 0xFFFFFFFF);
            }
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.x() < PANEL) return super.mouseDragged(event, dx, dy);
        centerX -= dx / scale;
        centerZ -= dy / scale;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scale = Math.clamp(scale * Math.pow(1.25, vertical), 1.0 / 32, 2);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!(getFocused() instanceof EditBox) && SeedMapMod.openKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

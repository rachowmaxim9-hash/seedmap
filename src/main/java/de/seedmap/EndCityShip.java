package de.seedmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Rebuilds an End City like Minecraft does (EndCityPieces), as boxes only, and checks for a ship.
 * No Minecraft classes, so testable on its own. The city's position and rotation do not matter here.
 */
final class EndCityShip {
    static final String[] PARTS = { "base_floor", "base_roof", "bridge_end", "bridge_gentle_stairs", "bridge_piece",
            "bridge_steep_stairs", "fat_tower_base", "fat_tower_middle", "fat_tower_top", "second_floor_1",
            "second_floor_2", "second_roof", "ship", "third_floor_1", "third_floor_2", "third_roof", "tower_base",
            "tower_piece", "tower_top" };

    // rotation 0..3 = 0, 90, 180, 270 degrees; {rotation, x, y, z}
    private static final int[][] TOWER_BRIDGES = { { 0, 1, -1, 0 }, { 1, 6, -1, 1 }, { 3, 0, -1, 5 }, { 2, 5, -1, 6 } };
    private static final int[][] FAT_BRIDGES = { { 0, 4, -1, 0 }, { 1, 12, -1, 4 }, { 3, 0, -1, 8 }, { 2, 8, -1, 12 } };

    private enum Section { HOUSE, TOWER, BRIDGE, FAT_TOWER }

    private static final class Piece {
        String name;
        int x, y, z, rot, depth;
        int[] box; // minX, minY, minZ, maxX, maxY, maxZ
    }

    private final Map<String, int[]> sizes;
    private final Random random;
    private boolean shipCreated;

    private EndCityShip(Random random, Map<String, int[]> sizes) {
        this.random = random;
        this.sizes = sizes;
    }

    static boolean hasShip(long seed, int cx, int cz, Map<String, int[]> sizes) {
        Random r = Placement.largeFeature(seed, cx, cz);
        r.nextInt(4); // city rotation
        EndCityShip city = new EndCityShip(r, sizes);
        List<Piece> pieces = new ArrayList<>();
        Piece p = city.piece("base_floor", 0, 0, 0, 0);
        pieces.add(p);
        p = city.add(pieces, p, -1, 0, -1, "second_floor_1", 0);
        p = city.add(pieces, p, -1, 4, -1, "third_floor_1", 0);
        p = city.add(pieces, p, -1, 8, -1, "third_roof", 0);
        city.recurse(Section.TOWER, 1, p, null, pieces);
        return pieces.stream().anyMatch(q -> q.name.equals("ship"));
    }

    private static int[] rotate(int x, int y, int z, int rot) {
        return switch (rot) {
            case 1 -> new int[] { -z, y, x };
            case 2 -> new int[] { -x, y, -z };
            case 3 -> new int[] { z, y, -x };
            default -> new int[] { x, y, z };
        };
    }

    private Piece piece(String name, int x, int y, int z, int rot) {
        Piece p = new Piece();
        p.name = name; p.x = x; p.y = y; p.z = z; p.rot = rot;
        int[] s = sizes.get(name);
        int[] c = rotate(s[0] - 1, s[1] - 1, s[2] - 1, rot);
        p.box = new int[] { x + Math.min(0, c[0]), y + Math.min(0, c[1]), z + Math.min(0, c[2]),
                x + Math.max(0, c[0]), y + Math.max(0, c[1]), z + Math.max(0, c[2]) };
        return p;
    }

    private Piece add(List<Piece> list, Piece parent, int x, int y, int z, String name, int rot) {
        int[] o = rotate(x, y, z, parent.rot);
        Piece p = piece(name, parent.x + o[0], parent.y + o[1], parent.z + o[2], rot);
        list.add(p);
        return p;
    }

    private boolean recurse(Section section, int depth, Piece parent, int[] start, List<Piece> pieces) {
        if (depth > 8) return false;
        List<Piece> list = new ArrayList<>();
        boolean ok = switch (section) {
            case HOUSE -> house(depth, parent, start, list);
            case TOWER -> tower(depth, parent, list);
            case BRIDGE -> bridge(depth, parent, list);
            case FAT_TOWER -> fatTower(depth, parent, list);
        };
        if (!ok) return false;
        int id = random.nextInt();
        for (Piece p : list) {
            p.depth = id;
            Piece hit = collision(pieces, p);
            if (hit != null && hit.depth != parent.depth) return false;
        }
        pieces.addAll(list);
        return true;
    }

    private static Piece collision(List<Piece> pieces, Piece p) {
        int[] a = p.box;
        for (Piece q : pieces) {
            int[] b = q.box;
            if (a[3] >= b[0] && a[0] <= b[3] && a[5] >= b[2] && a[2] <= b[5] && a[4] >= b[1] && a[1] <= b[4]) return q;
        }
        return null;
    }

    private boolean house(int depth, Piece parent, int[] start, List<Piece> out) {
        int r = parent.rot;
        Piece p = add(out, parent, start[0], start[1], start[2], "base_floor", r);
        int type = random.nextInt(3);
        if (type == 0) {
            add(out, p, -1, 4, -1, "base_roof", r);
        } else if (type == 1) {
            p = add(out, p, -1, 0, -1, "second_floor_2", r);
            p = add(out, p, -1, 8, -1, "second_roof", r);
            recurse(Section.TOWER, depth + 1, p, null, out);
        } else {
            p = add(out, p, -1, 0, -1, "second_floor_2", r);
            p = add(out, p, -1, 4, -1, "third_floor_2", r);
            p = add(out, p, -1, 8, -1, "third_roof", r);
            recurse(Section.TOWER, depth + 1, p, null, out);
        }
        return true;
    }

    private boolean tower(int depth, Piece parent, List<Piece> out) {
        int r = parent.rot;
        int ox = 3 + random.nextInt(2);
        int oz = 3 + random.nextInt(2);
        Piece p = add(out, parent, ox, -3, oz, "tower_base", r);
        p = add(out, p, 0, 7, 0, "tower_piece", r);
        Piece bridgeAt = random.nextInt(3) == 0 ? p : null;
        int height = 1 + random.nextInt(3);
        for (int i = 0; i < height; i++) {
            p = add(out, p, 0, 4, 0, "tower_piece", r);
            if (i < height - 1 && random.nextBoolean()) bridgeAt = p;
        }
        if (bridgeAt != null) {
            for (int[] b : TOWER_BRIDGES) {
                if (!random.nextBoolean()) continue;
                Piece end = add(out, bridgeAt, b[1], b[2], b[3], "bridge_end", (r + b[0]) % 4);
                recurse(Section.BRIDGE, depth + 1, end, null, out);
            }
        } else if (depth != 7) {
            return recurse(Section.FAT_TOWER, depth + 1, p, null, out);
        }
        add(out, p, -1, 4, -1, "tower_top", r);
        return true;
    }

    private boolean bridge(int depth, Piece parent, List<Piece> out) {
        int r = parent.rot;
        int length = random.nextInt(4) + 1;
        Piece p = add(out, parent, 0, 0, -4, "bridge_piece", r);
        p.depth = -1;
        int y = 0;
        for (int i = 0; i < length; i++) {
            if (random.nextBoolean()) {
                p = add(out, p, 0, y, -4, "bridge_piece", r);
                y = 0;
            } else {
                p = random.nextBoolean()
                        ? add(out, p, 0, y, -4, "bridge_steep_stairs", r)
                        : add(out, p, 0, y, -8, "bridge_gentle_stairs", r);
                y = 4;
            }
        }
        if (!shipCreated && random.nextInt(10 - depth) == 0) {
            int sx = -8 + random.nextInt(8);
            int sz = -70 + random.nextInt(10);
            add(out, p, sx, y, sz, "ship", r);
            shipCreated = true;
        } else if (!recurse(Section.HOUSE, depth + 1, p, new int[] { -3, y + 1, -11 }, out)) {
            return false;
        }
        p = add(out, p, 4, y, 0, "bridge_end", (r + 2) % 4);
        p.depth = -1;
        return true;
    }

    private boolean fatTower(int depth, Piece parent, List<Piece> out) {
        int r = parent.rot;
        Piece p = add(out, parent, -3, 4, -3, "fat_tower_base", r);
        p = add(out, p, 0, 4, 0, "fat_tower_middle", r);
        for (int i = 0; i < 2 && random.nextInt(3) != 0; i++) {
            p = add(out, p, 0, 8, 0, "fat_tower_middle", r);
            for (int[] b : FAT_BRIDGES) {
                if (!random.nextBoolean()) continue;
                Piece end = add(out, p, b[1], b[2], b[3], "bridge_end", (r + b[0]) % 4);
                recurse(Section.BRIDGE, depth + 1, end, null, out);
            }
        }
        add(out, p, -2, 8, -2, "fat_tower_top", r);
        return true;
    }
}

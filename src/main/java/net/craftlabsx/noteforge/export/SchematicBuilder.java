package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.model.Instrument;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class SchematicBuilder {
    private record Pos(int x, int y, int z) {}

    private static final String AIR = "minecraft:air";
    private static final String BASE = "minecraft:smooth_stone";
    private static final String DUST = "#dust";
    private static final int SPACING = 2;
    private static final int DUST_RANGE = 15;

    private SchematicBuilder() {}

    public static Structure build(NoteLayout.Result layout) {
        Map<Pos, String> grid = new HashMap<>();
        List<NoteLayout.Layer> layers = layout.layers();
        int maxZ = Math.max(0, (layers.size() - 1) * SPACING);

        Map<Integer, Integer> busDelay = new HashMap<>();
        int delay = 0;
        int since = 0;
        for (int z = 0; z <= maxZ; z++) {
            boolean lineZ = z % SPACING == 0 && z / SPACING < layers.size();
            if (since >= DUST_RANGE && !lineZ) {
                grid.put(new Pos(0, 1, z), "minecraft:repeater[delay=1,facing=south,locked=false,powered=false]");
                delay++;
                since = 0;
            } else {
                grid.put(new Pos(0, 1, z), DUST);
            }
            since++;
            busDelay.put(z, delay);
        }
        int startOffset = delay + 1;

        grid.put(new Pos(0, 1, -1), BASE);
        grid.put(new Pos(0, 2, -1), "minecraft:stone_button[face=floor,facing=south,powered=false]");

        for (int i = 0; i < layers.size(); i++) {
            int z = i * SPACING;
            TreeMap<Integer, NoteLayout.Placed> notes = new TreeMap<>(layers.get(i).notes());
            if (notes.isEmpty()) {
                continue;
            }
            int bd = busDelay.getOrDefault(z, 0);
            int x = 1;
            int prevStep = -1;
            boolean first = true;
            for (Map.Entry<Integer, NoteLayout.Placed> e : notes.entrySet()) {
                int gap = first ? e.getKey() + startOffset - bd : e.getKey() - prevStep;
                x = emitRepeaters(grid, z, x, gap);
                placeNote(grid, z, x, e.getValue());
                x++;
                prevStep = e.getKey();
                first = false;
            }
        }

        return normalize(grid);
    }

    private static int emitRepeaters(Map<Pos, String> grid, int z, int x, int delaySum) {
        if (delaySum < 1) {
            delaySum = 1;
        }
        while (delaySum > 0) {
            int d = Math.min(4, delaySum);
            grid.put(new Pos(x, 1, z), "minecraft:repeater[delay=" + d + ",facing=east,locked=false,powered=false]");
            grid.put(new Pos(x, 0, z), BASE);
            delaySum -= d;
            x++;
        }
        return x;
    }

    private static void placeNote(Map<Pos, String> grid, int z, int x, NoteLayout.Placed placed) {
        grid.put(new Pos(x, 1, z), "minecraft:note_block[instrument=" + instrumentName(placed.instrument())
                + ",note=" + placed.note() + ",powered=false]");
        grid.put(new Pos(x, 0, z), instrumentBlock(placed.instrument()));
    }

    private static Structure normalize(Map<Pos, String> grid) {
        Map<Pos, String> resolved = new HashMap<>();
        for (Map.Entry<Pos, String> e : grid.entrySet()) {
            resolved.put(e.getKey(), e.getValue().equals(DUST) ? dustState(grid, e.getKey()) : e.getValue());
        }

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Pos p : resolved.keySet()) {
            minX = Math.min(minX, p.x());
            minY = Math.min(minY, p.y());
            minZ = Math.min(minZ, p.z());
            maxX = Math.max(maxX, p.x());
            maxY = Math.max(maxY, p.y());
            maxZ = Math.max(maxZ, p.z());
        }

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                resolved.putIfAbsent(new Pos(x, minY, z), BASE);
            }
        }

        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        int length = maxZ - minZ + 1;
        List<String> palette = new ArrayList<>();
        palette.add(AIR);
        Map<String, Integer> index = new HashMap<>();
        index.put(AIR, 0);
        int[] blocks = new int[width * height * length];
        for (Map.Entry<Pos, String> e : resolved.entrySet()) {
            Pos p = e.getKey();
            int id = index.computeIfAbsent(e.getValue(), s -> {
                palette.add(s);
                return palette.size() - 1;
            });
            int x = p.x() - minX;
            int y = p.y() - minY;
            int z = p.z() - minZ;
            blocks[x + z * width + y * width * length] = id;
        }
        return new Structure(width, height, length, palette, blocks);
    }

    private static String dustState(Map<Pos, String> grid, Pos p) {
        String north = connection(grid, p, 0, -1, "north", "south");
        String south = connection(grid, p, 0, 1, "north", "south");
        String east = connection(grid, p, 1, 0, "east", "west");
        String west = connection(grid, p, -1, 0, "east", "west");
        return "minecraft:redstone_wire[east=" + east + ",north=" + north + ",power=0,south=" + south + ",west=" + west + "]";
    }

    private static String connection(Map<Pos, String> grid, Pos p, int dx, int dz, String axisA, String axisB) {
        String n = grid.get(new Pos(p.x() + dx, p.y(), p.z() + dz));
        if (n == null) {
            return "none";
        }
        if (n.equals(DUST) || n.startsWith("minecraft:redstone_wire")) {
            return "side";
        }
        if (n.startsWith("minecraft:repeater") && (n.contains("facing=" + axisA) || n.contains("facing=" + axisB))) {
            return "side";
        }
        return "none";
    }

    private static String instrumentName(Instrument instrument) {
        return instrument.name().toLowerCase();
    }

    private static String instrumentBlock(Instrument instrument) {
        return switch (instrument) {
            case HARP -> "minecraft:dirt";
            case BASS -> "minecraft:oak_planks";
            case BASEDRUM -> "minecraft:stone";
            case SNARE -> "minecraft:sand";
            case HAT -> "minecraft:glass";
            case BELL -> "minecraft:gold_block";
            case FLUTE -> "minecraft:packed_ice";
            case CHIME -> "minecraft:white_wool";
            case GUITAR -> "minecraft:bone_block";
            case XYLOPHONE -> "minecraft:clay";
            case IRON_XYLOPHONE -> "minecraft:iron_block";
            case COW_BELL -> "minecraft:soul_sand";
            case DIDGERIDOO -> "minecraft:pumpkin";
            case BIT -> "minecraft:emerald_block";
            case BANJO -> "minecraft:hay_block";
            case PLING -> "minecraft:glowstone";
        };
    }
}

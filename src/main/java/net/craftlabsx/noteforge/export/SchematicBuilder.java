package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.model.Instrument;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class SchematicBuilder {
    private record Pos(int x, int y, int z) {}

    private static final String AIR = "minecraft:air";
    private static final String BASE = "minecraft:smooth_stone";
    private static final String DUST = "#dust";

    private SchematicBuilder() {}

    public static Structure build(NoteLayout.ChordResult chords) {
        int maxChord = Math.max(1, chords.maxChord());
        int voices = (maxChord + 1) / 2;
        boolean support = chords.maxSnare() > 2;
        int pitch = support ? 4 : 3;

        List<TreeMap<Integer, NoteLayout.Placed[]>> voiceNotes = new ArrayList<>();
        for (int v = 0; v < voices; v++) {
            voiceNotes.add(new TreeMap<>());
        }
        for (Map.Entry<Integer, List<NoteLayout.Placed>> e : chords.ticks().entrySet()) {
            NoteLayout.Placed[] slot = assign(e.getValue(), voices, support);
            for (int v = 0; v < voices; v++) {
                if (slot[2 * v] != null || slot[2 * v + 1] != null) {
                    voiceNotes.get(v).put(e.getKey(), new NoteLayout.Placed[]{slot[2 * v], slot[2 * v + 1]});
                }
            }
        }

        Map<Pos, String> grid = new HashMap<>();
        grid.put(new Pos(0, 0, 0), BASE);
        grid.put(new Pos(1, 0, 0), "minecraft:stone_button[face=wall,facing=east,powered=false]");
        grid.put(new Pos(0, 1, 0), DUST);
        for (int m = 1; m <= pitch * (voices - 1); m++) {
            grid.put(new Pos(-m, m + 1, 0), DUST);
            grid.put(new Pos(-m, m, 0), BASE);
        }

        for (int v = 0; v < voices; v++) {
            TreeMap<Integer, NoteLayout.Placed[]> notes = voiceNotes.get(v);
            if (notes.isEmpty()) {
                continue;
            }
            int cx = -pitch * v;
            int ly = pitch * v + 1;
            int by = pitch * v;
            int z = 1;
            int prevTick = -1;
            boolean first = true;
            for (Map.Entry<Integer, NoteLayout.Placed[]> e : notes.entrySet()) {
                int gap = first ? e.getKey() + 1 : e.getKey() - prevTick;
                z = emitRepeaters(grid, cx, ly, by, z, gap);
                placeStep(grid, cx, ly, by, z, e.getValue());
                z++;
                prevTick = e.getKey();
                first = false;
            }
        }

        return normalize(grid, support, pitch, voices);
    }

    private static NoteLayout.Placed[] assign(List<NoteLayout.Placed> chord, int voices, boolean support) {
        NoteLayout.Placed[] slot = new NoteLayout.Placed[2 * voices];
        List<NoteLayout.Placed> sorted = new ArrayList<>(chord);
        sorted.sort(Comparator.comparingInt((NoteLayout.Placed p) -> p.instrument().ordinal())
                .thenComparingInt(NoteLayout.Placed::note));
        if (support) {
            for (int i = 0; i < sorted.size() && i < slot.length; i++) {
                slot[i] = sorted.get(i);
            }
            return slot;
        }
        List<NoteLayout.Placed> snares = new ArrayList<>();
        List<NoteLayout.Placed> others = new ArrayList<>();
        for (NoteLayout.Placed p : sorted) {
            (p.instrument() == Instrument.SNARE ? snares : others).add(p);
        }
        int idx = 0;
        for (NoteLayout.Placed s : snares) {
            if (idx < 2) {
                slot[idx++] = s;
            }
        }
        int k = 0;
        for (NoteLayout.Placed o : others) {
            while (k < slot.length && slot[k] != null) {
                k++;
            }
            if (k < slot.length) {
                slot[k++] = o;
            }
        }
        return slot;
    }

    private static int emitRepeaters(Map<Pos, String> grid, int cx, int ly, int by, int z, int delaySum) {
        if (delaySum < 1) {
            delaySum = 1;
        }
        while (delaySum > 0) {
            int d = Math.min(4, delaySum);
            grid.put(new Pos(cx, ly, z), "minecraft:repeater[delay=" + d + ",facing=north,locked=false,powered=false]");
            grid.put(new Pos(cx, by, z), BASE);
            delaySum -= d;
            z++;
        }
        return z;
    }

    private static void placeStep(Map<Pos, String> grid, int cx, int ly, int by, int z, NoteLayout.Placed[] notes) {
        grid.put(new Pos(cx, ly, z), BASE);
        grid.put(new Pos(cx, by, z), BASE);
        placeNote(grid, cx - 1, ly, by, z, notes[0]);
        placeNote(grid, cx + 1, ly, by, z, notes[1]);
    }

    private static void placeNote(Map<Pos, String> grid, int x, int ly, int by, int z, NoteLayout.Placed note) {
        if (note == null) {
            return;
        }
        grid.put(new Pos(x, ly, z), "minecraft:note_block[instrument=" + note.instrument().name().toLowerCase()
                + ",note=" + note.note() + ",powered=false]");
        grid.put(new Pos(x, by, z), instrumentBlock(note.instrument()));
    }

    private static Structure normalize(Map<Pos, String> grid, boolean support, int pitch, int voices) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Pos p : grid.keySet()) {
            minX = Math.min(minX, p.x());
            minZ = Math.min(minZ, p.z());
            maxX = Math.max(maxX, p.x());
            maxZ = Math.max(maxZ, p.z());
        }
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                grid.putIfAbsent(new Pos(x, -1, z), BASE);
            }
        }
        if (support) {
            for (int v = 1; v < voices; v++) {
                int y = pitch * v - 1;
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        grid.putIfAbsent(new Pos(x, y, z), BASE);
                    }
                }
            }
        }

        Map<Pos, String> resolved = new HashMap<>();
        for (Map.Entry<Pos, String> e : grid.entrySet()) {
            resolved.put(e.getKey(), e.getValue().equals(DUST) ? dustState(grid, e.getKey()) : e.getValue());
        }

        int loX = Integer.MAX_VALUE, loY = Integer.MAX_VALUE, loZ = Integer.MAX_VALUE;
        int hiX = Integer.MIN_VALUE, hiY = Integer.MIN_VALUE, hiZ = Integer.MIN_VALUE;
        for (Pos p : resolved.keySet()) {
            loX = Math.min(loX, p.x());
            loY = Math.min(loY, p.y());
            loZ = Math.min(loZ, p.z());
            hiX = Math.max(hiX, p.x());
            hiY = Math.max(hiY, p.y());
            hiZ = Math.max(hiZ, p.z());
        }
        int width = hiX - loX + 1;
        int height = hiY - loY + 1;
        int length = hiZ - loZ + 1;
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
            blocks[(p.x() - loX) + (p.z() - loZ) * width + (p.y() - loY) * width * length] = id;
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
        String same = grid.get(new Pos(p.x() + dx, p.y(), p.z() + dz));
        if (isWire(same) || alignedRepeater(same, axisA, axisB)) {
            return "side";
        }
        String up = grid.get(new Pos(p.x() + dx, p.y() + 1, p.z() + dz));
        String above = grid.get(new Pos(p.x(), p.y() + 1, p.z()));
        if (isSolid(same) && isWire(up) && above == null) {
            return "up";
        }
        String down = grid.get(new Pos(p.x() + dx, p.y() - 1, p.z() + dz));
        if (same == null && isWire(down)) {
            return "side";
        }
        return "none";
    }

    private static boolean isWire(String block) {
        return DUST.equals(block) || (block != null && block.startsWith("minecraft:redstone_wire"));
    }

    private static boolean alignedRepeater(String block, String axisA, String axisB) {
        return block != null && block.startsWith("minecraft:repeater")
                && (block.contains("facing=" + axisA) || block.contains("facing=" + axisB));
    }

    private static boolean isSolid(String block) {
        return block != null && !block.startsWith("minecraft:repeater")
                && !block.startsWith("minecraft:stone_button") && !isWire(block);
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

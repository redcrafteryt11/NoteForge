package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.model.Instrument;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class SchematicBuilder {
    private record Pos(int x, int y, int z) {}

    private static final String AIR = "minecraft:air";
    private static final String BASE = "minecraft:smooth_stone";
    private static final String DUST = "#dust";

    private SchematicBuilder() {}

    public static Structure build(NoteLayout.ChordResult chords) {
        return build(chords, false);
    }

    public static Structure build(NoteLayout.ChordResult chords, boolean velocity) {
        TreeMap<Integer, List<NoteLayout.Placed>> ticks = new TreeMap<>();
        int maxChord = 1;
        int maxSnare = 0;
        for (Map.Entry<Integer, List<NoteLayout.Placed>> e : chords.ticks().entrySet()) {
            List<NoteLayout.Placed> list = velocity ? expandVelocity(e.getValue()) : e.getValue();
            ticks.put(e.getKey(), list);
            maxChord = Math.max(maxChord, list.size());
            int snares = 0;
            for (NoteLayout.Placed p : list) {
                if (p.instrument() == Instrument.SNARE) {
                    snares++;
                }
            }
            maxSnare = Math.max(maxSnare, snares);
        }

        int voices = (maxChord + 1) / 2;
        boolean support = maxSnare > 2;
        int pitch = support ? 4 : 3;
        int rowPitchX = 3;

        List<TreeMap<Integer, NoteLayout.Placed[]>> voiceNotes = new ArrayList<>();
        for (int v = 0; v < voices; v++) {
            voiceNotes.add(new TreeMap<>());
        }
        for (Map.Entry<Integer, List<NoteLayout.Placed>> e : ticks.entrySet()) {
            NoteLayout.Placed[] slot = assign(e.getValue(), voices, support);
            for (int v = 0; v < voices; v++) {
                if (slot[2 * v] != null || slot[2 * v + 1] != null) {
                    voiceNotes.get(v).put(e.getKey(), new NoteLayout.Placed[]{slot[2 * v], slot[2 * v + 1]});
                }
            }
        }

        Set<Integer> bends = bendTicks(new ArrayList<>(ticks.keySet()), rowPitchX);

        Map<Pos, String> grid = new HashMap<>();
        grid.put(new Pos(0, 0, 0), BASE);
        grid.put(new Pos(1, 0, 0), "minecraft:stone_button[face=wall,facing=east,powered=false]");
        grid.put(new Pos(0, 1, 0), DUST);
        for (int m = 1; m <= pitch * (voices - 1); m++) {
            grid.put(new Pos(-m, m + 1, 0), DUST);
            grid.put(new Pos(-m, m, 0), BASE);
        }
        for (int v = 1; v < voices; v++) {
            int ly = pitch * v + 1;
            int nodeX = -pitch * v;
            for (int x = nodeX; x <= 0; x++) {
                grid.put(new Pos(x, ly, -1), DUST);
                grid.put(new Pos(x, ly - 1, -1), BASE);
            }
            grid.put(new Pos(0, ly, 0), DUST);
            grid.put(new Pos(0, ly - 1, 0), BASE);
        }

        for (int v = 0; v < voices; v++) {
            buildVoice(grid, voiceNotes.get(v), bends, v, pitch, rowPitchX);
        }

        return normalize(grid, support, pitch, voices);
    }

    private static Set<Integer> bendTicks(List<Integer> steps, int rowPitchX) {
        TreeSet<Integer> result = new TreeSet<>();
        int n = steps.size();
        if (n < 2) {
            return result;
        }
        long lz = n;
        for (int i = 0; i < n - 1; i++) {
            lz += (steps.get(i + 1) - steps.get(i) + 3) / 4;
        }
        int rows = Math.max(1, (int) Math.round(Math.sqrt((double) lz / rowPitchX)));
        if (rows <= 1) {
            return result;
        }
        double segTicks = (double) steps.get(n - 1) / rows;
        for (int k = 1; k < rows; k++) {
            double target = k * segTicks;
            int best = -1;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < n - 1; i++) {
                if (steps.get(i + 1) - steps.get(i) < 2) {
                    continue;
                }
                double dist = Math.abs((steps.get(i) + steps.get(i + 1)) / 2.0 - target);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = i;
                }
            }
            if (best >= 0) {
                result.add(steps.get(best));
            }
        }
        return result;
    }

    private static void buildVoice(Map<Pos, String> grid, TreeMap<Integer, NoteLayout.Placed[]> notes,
                                   Set<Integer> bends, int v, int pitch, int rowPitchX) {
        if (notes.isEmpty()) {
            return;
        }
        int ly = pitch * v + 1;
        int by = pitch * v;
        int cx = 0;
        int dir = 1;
        int z = 1;
        int lastTick = -1;

        TreeSet<Integer> events = new TreeSet<>();
        events.addAll(notes.keySet());
        events.addAll(bends);
        for (int tick : events) {
            NoteLayout.Placed[] note = notes.get(tick);
            if (note != null) {
                z = emitRepeaters(grid, cx, ly, by, z, dir, tick - lastTick, 1);
                placeStep(grid, cx, ly, by, z, note);
                z += dir;
                lastTick = tick;
            }
            if (bends.contains(tick)) {
                z = emitRepeaters(grid, cx, ly, by, z, dir, tick - lastTick, 0);
                int newCx = cx + rowPitchX;
                grid.put(new Pos(cx, ly, z), DUST);
                grid.put(new Pos(cx, by, z), BASE);
                for (int x = cx + 1; x <= newCx; x++) {
                    grid.put(new Pos(x, ly, z), DUST);
                    grid.put(new Pos(x, by, z), BASE);
                }
                cx = newCx;
                z -= dir;
                dir = -dir;
                lastTick = tick;
            }
        }
    }

    private static int emitRepeaters(Map<Pos, String> grid, int cx, int ly, int by, int z, int dir, int delaySum, int min) {
        if (delaySum < min) {
            delaySum = min;
        }
        String facing = dir > 0 ? "north" : "south";
        while (delaySum > 0) {
            int d = Math.min(4, delaySum);
            grid.put(new Pos(cx, ly, z), "minecraft:repeater[delay=" + d + ",facing=" + facing + ",locked=false,powered=false]");
            grid.put(new Pos(cx, by, z), BASE);
            delaySum -= d;
            z += dir;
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

    private static List<NoteLayout.Placed> expandVelocity(List<NoteLayout.Placed> chord) {
        List<NoteLayout.Placed> out = new ArrayList<>();
        for (NoteLayout.Placed p : chord) {
            int copies = p.velocity() >= 95 ? 3 : p.velocity() >= 75 ? 2 : 1;
            for (int k = 0; k < copies; k++) {
                out.add(p);
            }
        }
        return out;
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

    private static Structure normalize(Map<Pos, String> grid, boolean support, int pitch, int voices) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Pos p : grid.keySet()) {
            minX = Math.min(minX, p.x());
            minZ = Math.min(minZ, p.z());
            maxX = Math.max(maxX, p.x());
            maxZ = Math.max(maxZ, p.z());
        }
        for (int x = minX; x <= maxX; x++) {
            for (int zz = minZ; zz <= maxZ; zz++) {
                grid.putIfAbsent(new Pos(x, -1, zz), BASE);
            }
        }
        if (support) {
            for (int v = 1; v < voices; v++) {
                int y = pitch * v - 1;
                for (int x = minX; x <= maxX; x++) {
                    for (int zz = minZ; zz <= maxZ; zz++) {
                        grid.putIfAbsent(new Pos(x, y, zz), BASE);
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
            case FLUTE -> "minecraft:clay";
            case CHIME -> "minecraft:packed_ice";
            case GUITAR -> "minecraft:white_wool";
            case XYLOPHONE -> "minecraft:bone_block";
            case IRON_XYLOPHONE -> "minecraft:iron_block";
            case COW_BELL -> "minecraft:soul_sand";
            case DIDGERIDOO -> "minecraft:pumpkin";
            case BIT -> "minecraft:emerald_block";
            case BANJO -> "minecraft:hay_block";
            case PLING -> "minecraft:glowstone";
            case TRUMPET -> "minecraft:copper_block";
        };
    }
}

package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.export.nbt.NbtCompound;
import net.craftlabsx.noteforge.export.nbt.NbtList;
import net.craftlabsx.noteforge.export.nbt.NbtWriter;

import java.io.File;
import java.io.IOException;

public final class LitematicExporter {
    private LitematicExporter() {}

    public static void export(Structure structure, int dataVersion, File file, String name) throws IOException {
        int volume = structure.width * structure.height * structure.length;
        int nonAir = 0;
        for (int block : structure.blocks) {
            if (block != 0) {
                nonAir++;
            }
        }

        NbtList palette = new NbtList(10);
        for (String state : structure.palette) {
            palette.add(blockState(state));
        }

        int bits = 2;
        while (1 << bits < structure.palette.size()) {
            bits++;
        }

        NbtCompound region = new NbtCompound()
                .putCompound("Position", xyz(0, 0, 0))
                .putCompound("Size", xyz(structure.width, structure.height, structure.length))
                .putList("BlockStatePalette", palette)
                .putLongArray("BlockStates", pack(structure.blocks, bits))
                .putList("TileEntities", new NbtList(10))
                .putList("Entities", new NbtList(10))
                .putList("PendingBlockTicks", new NbtList(10))
                .putList("PendingFluidTicks", new NbtList(10));

        long now = System.currentTimeMillis();
        NbtCompound metadata = new NbtCompound()
                .putString("Name", name)
                .putString("Author", "")
                .putString("Description", "")
                .putCompound("EnclosingSize", xyz(structure.width, structure.height, structure.length))
                .putLong("TimeCreated", now)
                .putLong("TimeModified", now)
                .putInt("RegionCount", 1)
                .putInt("TotalVolume", volume)
                .putInt("TotalBlocks", nonAir);

        NbtCompound root = new NbtCompound()
                .putInt("Version", 6)
                .putInt("SubVersion", 1)
                .putInt("MinecraftDataVersion", dataVersion)
                .putCompound("Metadata", metadata)
                .putCompound("Regions", new NbtCompound().putCompound(name, region));

        NbtWriter.writeGzip(file, "", root);
    }

    private static long[] pack(int[] values, int bits) {
        long mask = (1L << bits) - 1;
        long[] out = new long[(int) Math.ceil(values.length * bits / 64.0)];
        for (int i = 0; i < values.length; i++) {
            long startBit = (long) i * bits;
            int startLong = (int) (startBit >> 6);
            int offset = (int) (startBit & 63);
            long value = values[i] & mask;
            out[startLong] |= value << offset;
            if (offset + bits > 64) {
                out[startLong + 1] |= value >>> (64 - offset);
            }
        }
        return out;
    }

    private static NbtCompound blockState(String state) {
        int bracket = state.indexOf('[');
        if (bracket < 0) {
            return new NbtCompound().putString("Name", state);
        }
        NbtCompound properties = new NbtCompound();
        for (String kv : state.substring(bracket + 1, state.length() - 1).split(",")) {
            int eq = kv.indexOf('=');
            properties.putString(kv.substring(0, eq), kv.substring(eq + 1));
        }
        return new NbtCompound()
                .putString("Name", state.substring(0, bracket))
                .putCompound("Properties", properties);
    }

    private static NbtCompound xyz(int x, int y, int z) {
        return new NbtCompound().putInt("x", x).putInt("y", y).putInt("z", z);
    }
}

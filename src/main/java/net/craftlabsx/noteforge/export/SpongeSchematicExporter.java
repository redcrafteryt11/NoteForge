package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.export.nbt.NbtCompound;
import net.craftlabsx.noteforge.export.nbt.NbtList;
import net.craftlabsx.noteforge.export.nbt.NbtWriter;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

public final class SpongeSchematicExporter {
    private SpongeSchematicExporter() {}

    public static void export(Structure structure, int dataVersion, File file, String name) throws IOException {
        NbtCompound palette = new NbtCompound();
        for (int i = 0; i < structure.palette.size(); i++) {
            palette.putInt(structure.palette.get(i), i);
        }

        NbtCompound blocks = new NbtCompound()
                .putCompound("Palette", palette)
                .putByteArray("Data", varints(structure.blocks))
                .putList("BlockEntities", new NbtList(10));

        NbtCompound schematic = new NbtCompound()
                .putInt("Version", 3)
                .putInt("DataVersion", dataVersion)
                .putCompound("Metadata", new NbtCompound().putString("Name", name))
                .putShort("Width", structure.width)
                .putShort("Height", structure.height)
                .putShort("Length", structure.length)
                .putIntArray("Offset", new int[]{0, 0, 0})
                .putCompound("Blocks", blocks);

        NbtWriter.writeGzip(file, "", new NbtCompound().putCompound("Schematic", schematic));
    }

    private static byte[] varints(int[] blocks) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int value : blocks) {
            while ((value & ~0x7F) != 0) {
                out.write(value & 0x7F | 0x80);
                value >>>= 7;
            }
            out.write(value);
        }
        return out.toByteArray();
    }
}

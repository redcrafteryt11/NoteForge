package net.craftlabsx.noteforge.export.nbt;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

public final class NbtWriter {
    private NbtWriter() {}

    public static void writeGzip(File file, String rootName, NbtCompound root) throws IOException {
        try (DataOutputStream out = new DataOutputStream(
                new GZIPOutputStream(new BufferedOutputStream(new FileOutputStream(file))))) {
            out.writeByte(10);
            out.writeUTF(rootName);
            writeCompound(out, root);
        }
    }

    private static void writeCompound(DataOutputStream out, NbtCompound compound) throws IOException {
        for (Map.Entry<String, Object> entry : compound.tags.entrySet()) {
            int type = typeOf(entry.getValue());
            out.writeByte(type);
            out.writeUTF(entry.getKey());
            writeValue(out, type, entry.getValue());
        }
        out.writeByte(0);
    }

    private static int typeOf(Object v) {
        if (v instanceof Byte) return 1;
        if (v instanceof Short) return 2;
        if (v instanceof Integer) return 3;
        if (v instanceof Long) return 4;
        if (v instanceof byte[]) return 7;
        if (v instanceof String) return 8;
        if (v instanceof NbtList) return 9;
        if (v instanceof NbtCompound) return 10;
        if (v instanceof int[]) return 11;
        if (v instanceof long[]) return 12;
        throw new IllegalArgumentException("Unsupported NBT value: " + v);
    }

    private static void writeValue(DataOutputStream out, int type, Object v) throws IOException {
        switch (type) {
            case 1 -> out.writeByte((Byte) v);
            case 2 -> out.writeShort((Short) v);
            case 3 -> out.writeInt((Integer) v);
            case 4 -> out.writeLong((Long) v);
            case 7 -> {
                byte[] a = (byte[]) v;
                out.writeInt(a.length);
                out.write(a);
            }
            case 8 -> out.writeUTF((String) v);
            case 9 -> {
                NbtList list = (NbtList) v;
                out.writeByte(list.items.isEmpty() ? 0 : list.elementType);
                out.writeInt(list.items.size());
                for (Object item : list.items) {
                    writeValue(out, list.elementType, item);
                }
            }
            case 10 -> writeCompound(out, (NbtCompound) v);
            case 11 -> {
                int[] a = (int[]) v;
                out.writeInt(a.length);
                for (int x : a) {
                    out.writeInt(x);
                }
            }
            case 12 -> {
                long[] a = (long[]) v;
                out.writeInt(a.length);
                for (long x : a) {
                    out.writeLong(x);
                }
            }
        }
    }
}

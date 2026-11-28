package net.craftlabsx.noteforge.export.nbt;

import java.util.LinkedHashMap;
import java.util.Map;

public final class NbtCompound {
    final Map<String, Object> tags = new LinkedHashMap<>();

    public NbtCompound putByte(String name, int value) {
        tags.put(name, (byte) value);
        return this;
    }

    public NbtCompound putShort(String name, int value) {
        tags.put(name, (short) value);
        return this;
    }

    public NbtCompound putInt(String name, int value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putLong(String name, long value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putString(String name, String value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putByteArray(String name, byte[] value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putIntArray(String name, int[] value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putLongArray(String name, long[] value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putCompound(String name, NbtCompound value) {
        tags.put(name, value);
        return this;
    }

    public NbtCompound putList(String name, NbtList value) {
        tags.put(name, value);
        return this;
    }
}

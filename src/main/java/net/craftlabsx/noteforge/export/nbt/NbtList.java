package net.craftlabsx.noteforge.export.nbt;

import java.util.ArrayList;
import java.util.List;

public final class NbtList {
    final int elementType;
    final List<Object> items = new ArrayList<>();

    public NbtList(int elementType) {
        this.elementType = elementType;
    }

    public NbtList add(NbtCompound compound) {
        items.add(compound);
        return this;
    }
}

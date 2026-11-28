package net.craftlabsx.noteforge.export;

import java.util.List;

public final class Structure {
    public final int width;
    public final int height;
    public final int length;
    public final List<String> palette;
    public final int[] blocks;

    public Structure(int width, int height, int length, List<String> palette, int[] blocks) {
        this.width = width;
        this.height = height;
        this.length = length;
        this.palette = palette;
        this.blocks = blocks;
    }
}

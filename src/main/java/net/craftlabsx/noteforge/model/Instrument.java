package net.craftlabsx.noteforge.model;

public enum Instrument {
    HARP("#6A9A3E", 54, 78, true),
    BASS("#A87F4C", 30, 54, true),
    BASEDRUM("#7F7F7F", 54, 78, false),
    SNARE("#D8CB98", 54, 78, false),
    HAT("#A9D3DB", 54, 78, false),
    BELL("#F2CF2E", 78, 102, true),
    FLUTE("#A0A6B3", 66, 90, true),
    CHIME("#8DB4F0", 78, 102, true),
    GUITAR("#E9ECEC", 42, 66, true),
    XYLOPHONE("#E2DCC4", 78, 102, true),
    IRON_XYLOPHONE("#B8BEC4", 54, 78, true),
    COW_BELL("#51402F", 66, 90, true),
    DIDGERIDOO("#E3901D", 30, 54, true),
    BIT("#2ABF5E", 54, 78, true),
    BANJO("#C9A43A", 54, 78, true),
    PLING("#E8B04A", 54, 78, true),
    TRUMPET("#C77B5B", 54, 78, true);

    public final String color;
    public final int low;
    public final int high;
    public final boolean pitched;

    Instrument(String color, int low, int high, boolean pitched) {
        this.color = color;
        this.low = low;
        this.high = high;
        this.pitched = pitched;
    }

    public boolean inRange(int pitch) {
        return !pitched || (pitch >= low && pitch <= high);
    }
}

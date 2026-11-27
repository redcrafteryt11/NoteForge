package net.craftlabsx.noteforge.model;

public enum Instrument {
    HARP("#6A9A3E"),
    BASS("#A87F4C"),
    BASEDRUM("#7F7F7F"),
    SNARE("#D8CB98"),
    HAT("#A9D3DB"),
    BELL("#F2CF2E"),
    FLUTE("#A0A6B3"),
    CHIME("#8DB4F0"),
    GUITAR("#E9ECEC"),
    XYLOPHONE("#E2DCC4"),
    IRON_XYLOPHONE("#B8BEC4"),
    COW_BELL("#51402F"),
    DIDGERIDOO("#E3901D"),
    BIT("#2ABF5E"),
    BANJO("#C9A43A"),
    PLING("#E8B04A");

    public final String color;

    Instrument(String color) {
        this.color = color;
    }
}

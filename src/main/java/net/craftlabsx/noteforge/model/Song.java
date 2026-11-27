package net.craftlabsx.noteforge.model;

import java.util.List;

public record Song(int ticksPerQuarter, List<Track> tracks) {
    public Song {
        tracks = List.copyOf(tracks);
    }
}

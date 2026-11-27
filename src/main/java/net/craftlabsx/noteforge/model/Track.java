package net.craftlabsx.noteforge.model;

import java.util.List;

public record Track(String name, Instrument instrument, List<Note> notes) {
    public Track {
        notes = List.copyOf(notes);
    }
}

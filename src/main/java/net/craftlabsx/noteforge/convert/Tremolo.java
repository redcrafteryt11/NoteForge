package net.craftlabsx.noteforge.convert;

import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.util.ArrayList;
import java.util.List;

public final class Tremolo {
    public enum Mode {
        OFF, LIGHT, STRONG;

        @Override
        public String toString() {
            return name().charAt(0) + name().substring(1).toLowerCase();
        }
    }

    private static final int THRESHOLD_STEPS = 4;

    private Tremolo() {}

    public static Song apply(Song song, Mode mode) {
        if (mode == Mode.OFF) {
            return song;
        }
        int intervalSteps = mode == Mode.STRONG ? 2 : 3;
        double msPerTick = song.ticksPerQuarter() > 0 && song.tempo() > 0
                ? 60000.0 / ((double) song.tempo() * song.ticksPerQuarter()) : 1;
        double midiPerStep = 100.0 / msPerTick;
        long interval = Math.max(1, Math.round(intervalSteps * midiPerStep));
        long threshold = Math.round(THRESHOLD_STEPS * midiPerStep);

        List<Track> tracks = new ArrayList<>();
        for (Track track : song.tracks()) {
            if (!track.instrument().pitched) {
                tracks.add(track);
                continue;
            }
            List<Note> notes = new ArrayList<>();
            for (Note note : track.notes()) {
                if (note.length() > threshold) {
                    for (long tick = note.tick(); tick < note.tick() + note.length(); tick += interval) {
                        notes.add(new Note(tick, note.pitch(), interval, note.velocity()));
                    }
                } else {
                    notes.add(note);
                }
            }
            tracks.add(new Track(track.name(), track.instrument(), notes));
        }
        return new Song(song.ticksPerQuarter(), song.tempo(), tracks);
    }
}

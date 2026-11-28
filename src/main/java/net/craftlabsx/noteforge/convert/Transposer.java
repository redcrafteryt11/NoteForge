package net.craftlabsx.noteforge.convert;

import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.util.ArrayList;
import java.util.List;

public final class Transposer {
    private Transposer() {}

    public static int bestShift(Song song) {
        int best = 0;
        int bestCount = Integer.MAX_VALUE;
        for (int shift = -12; shift <= 12; shift++) {
            int count = 0;
            for (Track track : song.tracks()) {
                for (Note note : track.notes()) {
                    int pitch = note.pitch() + shift;
                    if (pitch < 0 || pitch > 127 || !track.instrument().inRange(pitch)) {
                        count++;
                    }
                }
            }
            if (count < bestCount) {
                bestCount = count;
                best = shift;
            }
        }
        return best;
    }

    public static Song transpose(Song song, int semitones) {
        if (semitones == 0) {
            return song;
        }
        List<Track> tracks = new ArrayList<>();
        for (Track track : song.tracks()) {
            List<Note> notes = new ArrayList<>();
            for (Note note : track.notes()) {
                int pitch = Math.max(0, Math.min(127, note.pitch() + semitones));
                notes.add(new Note(note.tick(), pitch, note.length(), note.velocity()));
            }
            tracks.add(new Track(track.name(), track.instrument(), notes));
        }
        return new Song(song.ticksPerQuarter(), song.tempo(), tracks);
    }
}

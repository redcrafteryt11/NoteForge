package net.craftlabsx.noteforge.convert;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Track;

import java.util.ArrayList;
import java.util.List;

public final class TrackSplitter {
    private TrackSplitter() {}

    public static List<Track> splitByRange(Track track) {
        if (!track.instrument().pitched) {
            return List.of(track);
        }
        String base = track.name().replaceFirst(" \\((Bass|Harp|Bell)\\)$", "");
        List<Note> bass = new ArrayList<>();
        List<Note> harp = new ArrayList<>();
        List<Note> bell = new ArrayList<>();
        for (Note note : track.notes()) {
            int pitch = note.pitch();
            if (Instrument.HARP.inRange(pitch)) {
                harp.add(note);
            } else if (Instrument.BASS.inRange(pitch)) {
                bass.add(note);
            } else if (Instrument.BELL.inRange(pitch)) {
                bell.add(note);
            } else if (pitch < Instrument.BASS.low) {
                bass.add(note);
            } else {
                bell.add(note);
            }
        }
        List<Track> result = new ArrayList<>();
        if (!bass.isEmpty()) {
            result.add(new Track(base + " (Bass)", Instrument.BASS, bass));
        }
        if (!harp.isEmpty()) {
            result.add(new Track(base + " (Harp)", Instrument.HARP, harp));
        }
        if (!bell.isEmpty()) {
            result.add(new Track(base + " (Bell)", Instrument.BELL, bell));
        }
        if (result.isEmpty()) {
            result.add(track);
        }
        return result;
    }
}

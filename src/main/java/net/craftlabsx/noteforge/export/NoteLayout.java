package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class NoteLayout {
    public record Placed(Instrument instrument, int note, int velocity) {}

    public record Layer(String name, Map<Integer, Placed> notes) {}

    public record Result(List<Layer> layers, int maxTick, int merged) {}

    public record ChordResult(java.util.TreeMap<Integer, List<Placed>> ticks, int maxChord, int maxSnare, int merged) {}

    private NoteLayout() {}

    public static ChordResult chords(Song song, double tps) {
        double msPerTick = song.ticksPerQuarter() > 0 && song.tempo() > 0
                ? 60000.0 / ((double) song.tempo() * song.ticksPerQuarter()) : 1;
        Set<Long> seen = new HashSet<>();
        java.util.TreeMap<Integer, List<Placed>> ticks = new java.util.TreeMap<>();
        int merged = 0;
        for (Track track : song.tracks()) {
            for (Note note : track.notes()) {
                int tick = (int) Math.round(note.tick() * msPerTick * tps / 1000.0);
                int value = note(track.instrument(), note.pitch());
                if (!seen.add((long) tick << 16 | (long) track.instrument().ordinal() << 8 | value)) {
                    merged++;
                    continue;
                }
                int velocity = Math.max(0, Math.min(100, Math.round(note.velocity() * 100f / 127f)));
                ticks.computeIfAbsent(tick, k -> new java.util.ArrayList<>())
                        .add(new Placed(track.instrument(), value, velocity));
            }
        }
        int maxChord = 0;
        int maxSnare = 0;
        for (List<Placed> chord : ticks.values()) {
            maxChord = Math.max(maxChord, chord.size());
            int snares = 0;
            for (Placed p : chord) {
                if (p.instrument() == Instrument.SNARE) {
                    snares++;
                }
            }
            maxSnare = Math.max(maxSnare, snares);
        }
        return new ChordResult(ticks, maxChord, maxSnare, merged);
    }

    public static Result build(Song song, double tps) {
        double msPerTick = song.ticksPerQuarter() > 0 && song.tempo() > 0
                ? 60000.0 / ((double) song.tempo() * song.ticksPerQuarter()) : 1;
        Set<Long> seen = new HashSet<>();
        List<Layer> layers = new ArrayList<>();
        int maxTick = 0;
        int merged = 0;
        for (Track track : song.tracks()) {
            List<Note> notes = new ArrayList<>(track.notes());
            notes.sort(Comparator.comparingLong(Note::tick));
            List<Map<Integer, Placed>> trackLayers = new ArrayList<>();
            for (Note note : notes) {
                int tick = (int) Math.round(note.tick() * msPerTick * tps / 1000.0);
                int value = note(track.instrument(), note.pitch());
                if (!seen.add((long) tick << 16 | (long) track.instrument().ordinal() << 8 | value)) {
                    merged++;
                    continue;
                }
                int velocity = Math.max(0, Math.min(100, Math.round(note.velocity() * 100f / 127f)));
                Map<Integer, Placed> target = null;
                for (Map<Integer, Placed> layer : trackLayers) {
                    if (!layer.containsKey(tick)) {
                        target = layer;
                        break;
                    }
                }
                if (target == null) {
                    target = new HashMap<>();
                    trackLayers.add(target);
                }
                target.put(tick, new Placed(track.instrument(), value, velocity));
                maxTick = Math.max(maxTick, tick);
            }
            for (Map<Integer, Placed> layer : trackLayers) {
                layers.add(new Layer(track.name(), layer));
            }
        }
        return new Result(layers, maxTick, merged);
    }

    private static int note(Instrument instrument, int pitch) {
        if (!instrument.pitched) {
            return 12;
        }
        int p = pitch;
        while (p < instrument.low) {
            p += 12;
        }
        while (p > instrument.high) {
            p -= 12;
        }
        return p - instrument.low;
    }
}

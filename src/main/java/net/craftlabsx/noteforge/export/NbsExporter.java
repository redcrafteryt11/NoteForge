package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class NbsExporter {
    private static final int VERSION = 5;
    private static final int VANILLA_INSTRUMENTS = 16;
    private static final int DRUM_KEY = 45;
    private static final double TPS = 20;
    private static final int TEMPO = (int) (TPS * 100);

    private NbsExporter() {}

    private record NbsNote(int instrument, int key, int velocity) {}

    private record Layer(String name, Map<Integer, NbsNote> notes) {}

    public static void export(Song song, File file, String songName, String importName) throws IOException {
        double msPerTick = song.ticksPerQuarter() > 0 && song.tempo() > 0
                ? 60000.0 / ((double) song.tempo() * song.ticksPerQuarter()) : 1;
        Set<Long> seen = new HashSet<>();
        List<Layer> layers = new ArrayList<>();
        int songLength = 0;

        for (Track track : song.tracks()) {
            int instrument = nbsInstrument(track.instrument());
            List<Note> notes = new ArrayList<>(track.notes());
            notes.sort(Comparator.comparingLong(Note::tick));
            List<Map<Integer, NbsNote>> trackLayers = new ArrayList<>();
            for (Note note : notes) {
                int tick = (int) Math.round(note.tick() * msPerTick * TPS / 1000.0);
                int key = key(track.instrument(), note.pitch());
                if (!seen.add((long) tick << 16 | (long) instrument << 8 | key)) {
                    continue;
                }
                int velocity = clamp(Math.round(note.velocity() * 100f / 127f), 0, 100);
                Map<Integer, NbsNote> target = null;
                for (Map<Integer, NbsNote> layer : trackLayers) {
                    if (!layer.containsKey(tick)) {
                        target = layer;
                        break;
                    }
                }
                if (target == null) {
                    target = new HashMap<>();
                    trackLayers.add(target);
                }
                target.put(tick, new NbsNote(instrument, key, velocity));
                songLength = Math.max(songLength, tick);
            }
            for (Map<Integer, NbsNote> layer : trackLayers) {
                layers.add(new Layer(track.name(), layer));
            }
        }

        TreeMap<Integer, TreeMap<Integer, NbsNote>> grid = new TreeMap<>();
        for (int i = 0; i < layers.size(); i++) {
            for (Map.Entry<Integer, NbsNote> e : layers.get(i).notes().entrySet()) {
                grid.computeIfAbsent(e.getKey(), k -> new TreeMap<>()).put(i, e.getValue());
            }
        }

        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file))) {
            writeShort(out, 0);
            out.write(VERSION);
            out.write(VANILLA_INSTRUMENTS);
            writeShort(out, songLength);
            writeShort(out, layers.size());
            writeString(out, songName);
            writeString(out, "");
            writeString(out, "");
            writeString(out, "");
            writeShort(out, TEMPO);
            out.write(0);
            out.write(0);
            out.write(4);
            writeInt(out, 0);
            writeInt(out, 0);
            writeInt(out, 0);
            writeInt(out, 0);
            writeInt(out, 0);
            writeString(out, importName);
            out.write(0);
            out.write(0);
            writeShort(out, 0);

            int prevTick = -1;
            for (Map.Entry<Integer, TreeMap<Integer, NbsNote>> tickEntry : grid.entrySet()) {
                writeShort(out, tickEntry.getKey() - prevTick);
                prevTick = tickEntry.getKey();
                int prevLayer = -1;
                for (Map.Entry<Integer, NbsNote> layerEntry : tickEntry.getValue().entrySet()) {
                    writeShort(out, layerEntry.getKey() - prevLayer);
                    prevLayer = layerEntry.getKey();
                    NbsNote note = layerEntry.getValue();
                    out.write(note.instrument());
                    out.write(note.key());
                    out.write(note.velocity());
                    out.write(100);
                    writeShort(out, 0);
                }
                writeShort(out, 0);
            }
            writeShort(out, 0);

            for (Layer layer : layers) {
                writeString(out, layer.name());
                out.write(0);
                out.write(100);
                out.write(100);
            }

            out.write(0);
        }
    }

    private static int key(Instrument instrument, int pitch) {
        if (!instrument.pitched) {
            return DRUM_KEY;
        }
        int p = pitch;
        while (p < instrument.low) {
            p += 12;
        }
        while (p > instrument.high) {
            p -= 12;
        }
        return 33 + (p - instrument.low);
    }

    private static int nbsInstrument(Instrument instrument) {
        return switch (instrument) {
            case HARP -> 0;
            case BASS -> 1;
            case BASEDRUM -> 2;
            case SNARE -> 3;
            case HAT -> 4;
            case GUITAR -> 5;
            case FLUTE -> 6;
            case BELL -> 7;
            case CHIME -> 8;
            case XYLOPHONE -> 9;
            case IRON_XYLOPHONE -> 10;
            case COW_BELL -> 11;
            case DIDGERIDOO -> 12;
            case BIT -> 13;
            case BANJO -> 14;
            case PLING -> 15;
        };
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void writeShort(OutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }

    private static void writeInt(OutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
        out.write((v >> 16) & 0xFF);
        out.write((v >> 24) & 0xFF);
    }

    private static void writeString(OutputStream out, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.ISO_8859_1);
        writeInt(out, bytes.length);
        out.write(bytes);
    }
}

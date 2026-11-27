package net.craftlabsx.noteforge.convert;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MidiImporter {
    private MidiImporter() {}

    public static Song read(File file) throws IOException {
        Sequence sequence;
        try {
            sequence = MidiSystem.getSequence(file);
        } catch (InvalidMidiDataException e) {
            throw new IOException("Invalid MIDI file", e);
        }
        List<Track> tracks = new ArrayList<>();
        int index = 1;
        for (javax.sound.midi.Track midiTrack : sequence.getTracks()) {
            Track track = readTrack(midiTrack, index);
            if (track != null) {
                tracks.add(track);
                index++;
            }
        }
        return new Song(sequence.getResolution(), readTempo(sequence), tracks);
    }

    private static int readTempo(Sequence sequence) {
        int tempo = 120;
        long best = Long.MAX_VALUE;
        for (javax.sound.midi.Track midiTrack : sequence.getTracks()) {
            for (int i = 0; i < midiTrack.size(); i++) {
                MidiEvent event = midiTrack.get(i);
                if (event.getMessage() instanceof MetaMessage mm && mm.getType() == 0x51
                        && mm.getData().length == 3 && event.getTick() < best) {
                    byte[] d = mm.getData();
                    int micros = (d[0] & 0xFF) << 16 | (d[1] & 0xFF) << 8 | (d[2] & 0xFF);
                    if (micros > 0) {
                        tempo = (int) Math.round(60_000_000.0 / micros);
                        best = event.getTick();
                    }
                }
            }
        }
        return tempo;
    }

    private static Track readTrack(javax.sound.midi.Track midiTrack, int index) {
        List<Note> notes = new ArrayList<>();
        Map<Integer, Deque<long[]>> open = new HashMap<>();
        String name = null;
        int channel = -1;
        for (int i = 0; i < midiTrack.size(); i++) {
            MidiEvent event = midiTrack.get(i);
            MidiMessage message = event.getMessage();
            if (message instanceof ShortMessage sm) {
                int key = sm.getChannel() << 8 | sm.getData1();
                if (sm.getCommand() == ShortMessage.NOTE_ON && sm.getData2() > 0) {
                    open.computeIfAbsent(key, k -> new ArrayDeque<>())
                            .add(new long[]{event.getTick(), sm.getData2()});
                    if (channel < 0) channel = sm.getChannel();
                } else if (isNoteOff(sm)) {
                    Deque<long[]> starts = open.get(key);
                    if (starts != null && !starts.isEmpty()) {
                        long[] start = starts.poll();
                        long length = Math.max(1, event.getTick() - start[0]);
                        notes.add(new Note(start[0], sm.getData1(), length, (int) start[1]));
                    }
                }
            } else if (message instanceof MetaMessage mm && mm.getType() == 0x03 && name == null) {
                name = new String(mm.getData(), StandardCharsets.UTF_8).trim();
            }
        }
        if (notes.isEmpty()) {
            return null;
        }
        notes.sort(Comparator.comparingLong(Note::tick));
        Instrument instrument = channel == 9 ? Instrument.BASEDRUM : Instrument.HARP;
        if (name == null || name.isBlank()) {
            name = "Track " + index;
        }
        return new Track(name, instrument, notes);
    }

    private static boolean isNoteOff(ShortMessage sm) {
        return sm.getCommand() == ShortMessage.NOTE_OFF
                || (sm.getCommand() == ShortMessage.NOTE_ON && sm.getData2() == 0);
    }
}

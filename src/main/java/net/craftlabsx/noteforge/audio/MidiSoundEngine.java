package net.craftlabsx.noteforge.audio;

import net.craftlabsx.noteforge.model.Instrument;

import javax.sound.midi.MidiChannel;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Synthesizer;
import java.util.EnumMap;
import java.util.Map;

public class MidiSoundEngine implements SoundEngine {
    private static final int DRUM_CHANNEL = 9;

    private final Synthesizer synth;
    private final MidiChannel[] channels;
    private final Map<Instrument, Integer> channelOf = new EnumMap<>(Instrument.class);
    private final Map<Instrument, Integer> drumKeyOf = new EnumMap<>(Instrument.class);

    public MidiSoundEngine() {
        try {
            synth = MidiSystem.getSynthesizer();
            synth.open();
        } catch (MidiUnavailableException e) {
            throw new IllegalStateException("No MIDI synthesizer available", e);
        }
        channels = synth.getChannels();
        drumKeyOf.put(Instrument.BASEDRUM, 36);
        drumKeyOf.put(Instrument.SNARE, 38);
        drumKeyOf.put(Instrument.HAT, 42);
        assignChannels();
    }

    private void assignChannels() {
        int next = 0;
        for (Instrument instrument : Instrument.values()) {
            if (!instrument.pitched) {
                continue;
            }
            if (next == DRUM_CHANNEL) {
                next++;
            }
            int channel = next++;
            channelOf.put(instrument, channel);
            channels[channel].programChange(program(instrument));
        }
    }

    private static int program(Instrument instrument) {
        return switch (instrument) {
            case HARP -> 46;
            case BASS -> 32;
            case BELL -> 14;
            case FLUTE -> 73;
            case CHIME -> 9;
            case GUITAR -> 24;
            case XYLOPHONE -> 13;
            case IRON_XYLOPHONE -> 11;
            case COW_BELL -> 113;
            case DIDGERIDOO -> 58;
            case BIT -> 80;
            case BANJO -> 105;
            case PLING -> 4;
            case TRUMPET -> 56;
            default -> 0;
        };
    }

    @Override
    public void noteOn(Instrument instrument, int pitch, int velocity) {
        if (instrument.pitched) {
            channels[channelOf.get(instrument)].noteOn(pitch, velocity);
        } else {
            channels[DRUM_CHANNEL].noteOn(drumKeyOf.get(instrument), velocity);
        }
    }

    @Override
    public void noteOff(Instrument instrument, int pitch) {
        if (instrument.pitched) {
            channels[channelOf.get(instrument)].noteOff(pitch);
        } else {
            channels[DRUM_CHANNEL].noteOff(drumKeyOf.get(instrument));
        }
    }

    @Override
    public void stopAll() {
        for (MidiChannel channel : channels) {
            channel.allNotesOff();
            channel.allSoundOff();
        }
    }

    @Override
    public void close() {
        stopAll();
        synth.close();
    }
}

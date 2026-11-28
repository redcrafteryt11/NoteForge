package net.craftlabsx.noteforge.audio;

import net.craftlabsx.noteforge.model.Instrument;

public interface SoundEngine extends AutoCloseable {
    void noteOn(Instrument instrument, int pitch, int velocity);

    void noteOff(Instrument instrument, int pitch);

    void stopAll();

    @Override
    void close();
}

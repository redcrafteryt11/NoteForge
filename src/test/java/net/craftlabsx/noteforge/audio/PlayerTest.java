package net.craftlabsx.noteforge.audio;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerTest {
    @Test
    void silencingStopsSoundingNotesAndSkipsNewOnes() {
        List<String> log = new ArrayList<>();
        Player player = new Player(new SoundEngine() {
            public void noteOn(Instrument instrument, int pitch, int velocity) { log.add("on " + pitch); }
            public void noteOff(Instrument instrument, int pitch) { log.add("off " + pitch); }
            public void stopAll() {}
            public void close() {}
        });
        player.setSong(new Song(1, 60, List.of(
                new Track("a", Instrument.HARP, List.of(new Note(0, 60, 10, 100))),
                new Track("b", Instrument.BASS, List.of(new Note(0, 64, 10, 100), new Note(2, 67, 1, 100))))));
        player.advance(0);
        player.advance(1_000_000);
        player.setSilent(Set.of(1));
        player.advance(2_500_000_000L);
        player.setSilent(Set.of());
        assertEquals(List.of("on 60", "on 64", "off 64"), log);
    }
}

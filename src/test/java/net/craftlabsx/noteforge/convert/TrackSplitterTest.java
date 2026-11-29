package net.craftlabsx.noteforge.convert;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Track;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TrackSplitterTest {
    @Test
    void splitKeepsOneRangeSuffix() {
        Track vocals = new Track("Vocals", Instrument.HARP, List.of(new Note(0, 40, 1, 100), new Note(0, 60, 1, 100)));
        List<Track> first = TrackSplitter.splitByRange(vocals);
        assertEquals(List.of("Vocals (Bass)", "Vocals (Harp)"), first.stream().map(Track::name).toList());
        List<Track> again = TrackSplitter.splitByRange(first.get(1));
        assertEquals(List.of("Vocals (Harp)"), again.stream().map(Track::name).toList());
    }

    @Test
    void drumTracksAreNotSplit() {
        Track drums = new Track("Drums", Instrument.BASEDRUM, List.of(new Note(0, 36, 1, 100), new Note(0, 42, 1, 100)));
        List<Track> result = TrackSplitter.splitByRange(drums);
        assertEquals(1, result.size());
        assertSame(drums, result.get(0));
    }
}

package net.craftlabsx.noteforge.ui;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackSidebarTest {
    @Test
    void silentCombinesMuteAndSolo() {
        assertEquals(Set.of(), TrackSidebar.silent(3, Set.of(), Set.of()));
        assertEquals(Set.of(1), TrackSidebar.silent(3, Set.of(1), Set.of()));
        assertEquals(Set.of(0, 2), TrackSidebar.silent(3, Set.of(), Set.of(1)));
        assertEquals(Set.of(0, 1, 2), TrackSidebar.silent(3, Set.of(1), Set.of(1)));
    }
}

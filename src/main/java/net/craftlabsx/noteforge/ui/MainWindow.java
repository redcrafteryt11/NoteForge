package net.craftlabsx.noteforge.ui;

import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import net.craftlabsx.noteforge.convert.MidiImporter;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainWindow extends BorderPane {
    private final PianoRoll pianoRoll = new PianoRoll();
    private final TrackSidebar sidebar = new TrackSidebar();
    private final StatusBar statusBar = new StatusBar();
    private Song song;

    public MainWindow() {
        getStyleClass().add("main-window");
        Toolbar toolbar = new Toolbar();
        toolbar.setOnOpen(this::openFile);
        sidebar.setOnInstrumentChange(this::changeInstrument);
        setTop(toolbar);
        setLeft(sidebar);
        setCenter(pianoRoll);
        setBottom(statusBar);
    }

    private void openFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open MIDI");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("MIDI files", "*.mid", "*.midi"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) {
            load(file);
        }
    }

    public void load(File file) {
        try {
            song = MidiImporter.read(file);
            pianoRoll.setSong(song);
            sidebar.setSong(song);
            statusBar.setTempo(song.tempo());
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not read MIDI file:\n" + e.getMessage()).showAndWait();
        }
    }

    private void changeInstrument(int index, Instrument instrument) {
        if (song == null || index < 0 || index >= song.tracks().size()) {
            return;
        }
        Track old = song.tracks().get(index);
        if (old.instrument() == instrument) {
            return;
        }
        List<Track> updated = new ArrayList<>(song.tracks());
        updated.set(index, new Track(old.name(), instrument, old.notes()));
        song = new Song(song.ticksPerQuarter(), song.tempo(), updated);
        pianoRoll.setSong(song, false);
    }
}

package net.craftlabsx.noteforge.ui;

import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import net.craftlabsx.noteforge.convert.MidiImporter;
import net.craftlabsx.noteforge.model.Song;

import java.io.File;
import java.io.IOException;

public class MainWindow extends BorderPane {
    private final PianoRoll pianoRoll = new PianoRoll();
    private final TrackSidebar sidebar = new TrackSidebar();

    public MainWindow() {
        getStyleClass().add("main-window");
        Toolbar toolbar = new Toolbar();
        toolbar.setOnOpen(this::openFile);
        setTop(toolbar);
        setLeft(sidebar);
        setCenter(pianoRoll);
        setBottom(new StatusBar());
    }

    private void openFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open MIDI");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("MIDI files", "*.mid", "*.midi"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            Song song = MidiImporter.read(file);
            pianoRoll.setSong(song);
            sidebar.setSong(song);
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not read MIDI file:\n" + e.getMessage()).showAndWait();
        }
    }
}

package net.craftlabsx.noteforge.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import net.craftlabsx.noteforge.audio.MidiSoundEngine;
import net.craftlabsx.noteforge.audio.Player;
import net.craftlabsx.noteforge.convert.MidiImporter;
import net.craftlabsx.noteforge.convert.TrackSplitter;
import net.craftlabsx.noteforge.convert.Transposer;
import net.craftlabsx.noteforge.convert.Tremolo;
import net.craftlabsx.noteforge.export.LitematicExporter;
import net.craftlabsx.noteforge.export.MinecraftVersion;
import net.craftlabsx.noteforge.export.NbsExporter;
import net.craftlabsx.noteforge.export.NoteLayout;
import net.craftlabsx.noteforge.export.SchematicBuilder;
import net.craftlabsx.noteforge.export.SpongeSchematicExporter;
import net.craftlabsx.noteforge.export.Structure;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MainWindow extends BorderPane {
    private final PianoRoll pianoRoll = new PianoRoll();
    private final TrackSidebar sidebar = new TrackSidebar();
    private final StatusBar statusBar = new StatusBar();
    private final Player player = new Player(new MidiSoundEngine());
    private Song song;
    private File sourceFile;

    public MainWindow() {
        getStyleClass().add("main-window");
        Toolbar toolbar = new Toolbar();
        toolbar.setOnOpen(this::openFile);
        toolbar.setOnExportNbs(this::exportNbs);
        toolbar.setOnExportSchem(() -> exportSchematic(false));
        toolbar.setOnExportLitematic(() -> exportSchematic(true));
        toolbar.setOnExportDebug(this::exportDebug);
        toolbar.setOnExportFold(this::exportDebugFold);
        toolbar.setOnExportVelocity(this::exportDebugVelocity);
        toolbar.setOnPlayPause(player::toggle);
        toolbar.setOnStop(player::stop);
        sidebar.setOnInstrumentChange(this::changeInstrument);
        sidebar.setOnSplit(this::splitTrack);
        sidebar.setOnSilentChange(player::setSilent);
        player.setOnTick(this::onTick);
        player.setOnState(toolbar::setPlaying);
        setTop(toolbar);
        setLeft(sidebar);
        setCenter(pianoRoll);
        setBottom(statusBar);
        installSpaceKey();
    }

    public void load(File file) {
        try {
            song = MidiImporter.read(file);
            sourceFile = file;
            pianoRoll.setSong(song);
            sidebar.setSong(song);
            statusBar.setTempo(song.tempo());
            player.setSong(song);
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not read MIDI file:\n" + e.getMessage()).showAndWait();
        }
    }

    private void exportNbs() {
        if (song == null) {
            return;
        }
        ChoiceDialog<Tremolo.Mode> tremoloDialog = new ChoiceDialog<>(Tremolo.Mode.OFF, Tremolo.Mode.values());
        tremoloDialog.setTitle("Note Block Studio export");
        tremoloDialog.setHeaderText(null);
        tremoloDialog.setContentText("Tremolo:");
        Optional<Tremolo.Mode> tremolo = tremoloDialog.showAndWait();
        if (tremolo.isEmpty()) {
            return;
        }
        Song exportSong = Tremolo.apply(song, tremolo.get());
        String base = baseName(sourceFile);
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Note Block Studio");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Note Block Studio", "*.nbs"));
        chooser.setInitialFileName(base + ".nbs");
        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            NbsExporter.export(exportSong, file, base, sourceFile != null ? sourceFile.getName() : "");
            statusBar.setStatus("Exported to " + file.getAbsolutePath());
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not export:\n" + e.getMessage()).showAndWait();
        }
    }

    private void exportSchematic(boolean litematic) {
        if (song == null) {
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Export schematic");
        ComboBox<MinecraftVersion> versionBox = new ComboBox<>();
        versionBox.getItems().setAll(MinecraftVersion.values());
        versionBox.setValue(MinecraftVersion.V26_3);
        ComboBox<Tremolo.Mode> tremoloBox = new ComboBox<>();
        tremoloBox.getItems().setAll(Tremolo.Mode.values());
        tremoloBox.setValue(Tremolo.Mode.OFF);
        CheckBox autoTranspose = new CheckBox("Auto-transpose to fewest out-of-range notes");
        CheckBox velocityStacking = new CheckBox("Velocity stacking");
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.addRow(0, new Label("Minecraft version:"), versionBox);
        grid.addRow(1, new Label("Tremolo:"), tremoloBox);
        grid.add(autoTranspose, 0, 2, 2, 1);
        grid.add(velocityStacking, 0, 3, 2, 1);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Optional<ButtonType> choice = dialog.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }
        MinecraftVersion version = versionBox.getValue();
        boolean velocity = velocityStacking.isSelected();
        Song exportSong = Tremolo.apply(song, tremoloBox.getValue());
        int shift = 0;
        if (autoTranspose.isSelected()) {
            shift = Transposer.bestShift(exportSong);
            exportSong = Transposer.transpose(exportSong, shift);
        }
        String base = baseName(sourceFile);
        String ext = litematic ? ".litematic" : ".schem";
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export schematic");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                litematic ? "Litematica" : "WorldEdit schematic", "*" + ext));
        chooser.setInitialFileName(base + ext);
        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            NoteLayout.ChordResult chords = NoteLayout.chords(exportSong, 10);
            Structure structure = SchematicBuilder.build(chords, velocity);
            if (litematic) {
                LitematicExporter.export(structure, version.dataVersion, file, base);
            } else {
                SpongeSchematicExporter.export(structure, version.dataVersion, file, base);
            }
            String message = "Exported to " + file.getAbsolutePath();
            if (shift != 0) {
                message += " (transposed " + (shift > 0 ? "+" : "") + shift + ")";
            }
            if (chords.merged() > 0) {
                message += "   Warning: " + chords.merged() + " notes merged by 10 TPS quantize";
            }
            statusBar.setStatus(message);
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not export:\n" + e.getMessage()).showAndWait();
        }
    }

    private void exportDebug() {
        List<Note> notes = List.of(
                new Note(0, 60, 240, 100),
                new Note(96, 62, 240, 100),
                new Note(192, 64, 240, 100),
                new Note(288, 65, 240, 100),
                new Note(960, 60, 240, 100),
                new Note(960, 64, 240, 100),
                new Note(960, 67, 240, 100));
        saveDebug(new Song(480, 120, List.of(new Track("Debug", Instrument.HARP, notes))), "noteforge-debug", false);
    }

    private void exportDebugFold() {
        List<Note> notes = new ArrayList<>();
        int step = 96;
        int tick = 0;
        for (int i = 0; i < 15; i++) {
            notes.add(new Note(tick, 60 + i % 12, 80, 100));
            tick += step;
        }
        for (int p : new int[]{60, 64, 67}) {
            notes.add(new Note(tick, p, 80, 100));
        }
        tick += 3 * step;
        for (int p : new int[]{62, 65, 69}) {
            notes.add(new Note(tick, p, 80, 100));
        }
        tick += step;
        for (int i = 0; i < 15; i++) {
            notes.add(new Note(tick, 67 - i % 12, 80, 100));
            tick += step;
        }
        tick += 3 * step;
        for (int i = 0; i < 15; i++) {
            notes.add(new Note(tick, 60 + i % 12, 80, 100));
            tick += step;
        }
        saveDebug(new Song(480, 120, List.of(new Track("Fold", Instrument.HARP, notes))), "noteforge-fold", false);
    }

    private void exportDebugVelocity() {
        List<Note> notes = List.of(
                new Note(0, 60, 240, 60),
                new Note(480, 60, 240, 100),
                new Note(960, 60, 240, 127));
        saveDebug(new Song(480, 120, List.of(new Track("Velocity", Instrument.HARP, notes))), "noteforge-velocity", true);
    }

    private void saveDebug(Song song, String name, boolean velocity) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export debug schematic");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("WorldEdit schematic", "*.schem"));
        chooser.setInitialFileName(name + ".schem");
        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            Structure structure = SchematicBuilder.build(NoteLayout.chords(song, 10), velocity);
            SpongeSchematicExporter.export(structure, MinecraftVersion.V26_3.dataVersion, file, name);
            statusBar.setStatus("Exported debug to " + file.getAbsolutePath());
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not export:\n" + e.getMessage()).showAndWait();
        }
    }

    private static String baseName(File file) {
        if (file == null) {
            return "song";
        }
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    public void close() {
        player.close();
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
        player.setSong(song);
    }

    private void splitTrack(int index) {
        if (song == null || index < 0 || index >= song.tracks().size()) {
            return;
        }
        List<Track> parts = TrackSplitter.splitByRange(song.tracks().get(index));
        if (parts.size() == 1 && parts.get(0) == song.tracks().get(index)) {
            return;
        }
        List<Track> updated = new ArrayList<>(song.tracks());
        updated.remove(index);
        updated.addAll(index, parts);
        song = new Song(song.ticksPerQuarter(), song.tempo(), updated);
        pianoRoll.setSong(song, false);
        sidebar.setSong(song);
        player.setSong(song);
    }

    private void onTick(double tick) {
        pianoRoll.setPlayhead(tick);
        if (song != null && song.ticksPerQuarter() > 0) {
            long t = (long) tick;
            int ppq = song.ticksPerQuarter();
            long beats = t / ppq;
            statusBar.setPosition((int) (beats / 4) + 1, (int) (beats % 4) + 1, (int) (t % ppq));
        }
    }

    private void installSpaceKey() {
        sceneProperty().addListener((o, oldScene, scene) -> {
            if (scene != null) {
                scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                    if (e.getCode() == KeyCode.SPACE && !(scene.getFocusOwner() instanceof ComboBox)) {
                        player.toggle();
                        e.consume();
                    }
                });
            }
        });
    }
}

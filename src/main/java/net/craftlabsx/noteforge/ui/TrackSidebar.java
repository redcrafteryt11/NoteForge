package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class TrackSidebar extends VBox {
    private final ListView<Track> tracks = new ListView<>();
    private final Set<Integer> muted = new HashSet<>();
    private final Set<Integer> soloed = new HashSet<>();
    private BiConsumer<Integer, Instrument> onInstrumentChange = (i, instrument) -> {};
    private IntConsumer onSplit = i -> {};
    private Consumer<Set<Integer>> onSilentChange = s -> {};

    public TrackSidebar() {
        getStyleClass().add("sidebar");
        setPrefWidth(280);
        Label header = new Label("Tracks");
        header.getStyleClass().add("sidebar-header");
        tracks.getStyleClass().add("track-list");
        tracks.setCellFactory(list -> new TrackCell());
        VBox.setVgrow(tracks, Priority.ALWAYS);
        getChildren().addAll(header, tracks);
    }

    public void setSong(Song song) {
        muted.clear();
        soloed.clear();
        tracks.getItems().setAll(song.tracks());
        onSilentChange.accept(Set.of());
    }

    public void setOnSilentChange(Consumer<Set<Integer>> handler) {
        this.onSilentChange = handler;
    }

    static Set<Integer> silent(int count, Set<Integer> muted, Set<Integer> soloed) {
        Set<Integer> silent = new HashSet<>(muted);
        for (int i = 0; i < count && !soloed.isEmpty(); i++) {
            if (!soloed.contains(i)) {
                silent.add(i);
            }
        }
        return silent;
    }

    private void toggle(Set<Integer> set, int index, boolean on) {
        if (on) {
            set.add(index);
        } else {
            set.remove(index);
        }
        onSilentChange.accept(silent(tracks.getItems().size(), muted, soloed));
    }

    public void setOnInstrumentChange(BiConsumer<Integer, Instrument> handler) {
        this.onInstrumentChange = handler;
    }

    public void setOnSplit(IntConsumer handler) {
        this.onSplit = handler;
    }

    private final class TrackCell extends ListCell<Track> {
        private final Label name = new Label();
        private final ComboBox<Instrument> instrument = new ComboBox<>();
        private final CheckBox mute = toggleBox("M", "Mute", muted);
        private final CheckBox solo = toggleBox("S", "Solo", soloed);
        private final VBox row;
        private final ContextMenu menu;
        private boolean syncing;

        TrackCell() {
            name.getStyleClass().add("track-name");
            name.setMaxWidth(Double.MAX_VALUE);
            instrument.getItems().setAll(Instrument.values());
            instrument.getStyleClass().add("instrument-select");
            instrument.setButtonCell(new InstrumentCell());
            instrument.setCellFactory(list -> new InstrumentCell());
            instrument.setMinWidth(110);
            instrument.setPrefWidth(110);
            instrument.valueProperty().addListener((o, a, b) -> {
                if (!syncing && b != null && getIndex() >= 0) {
                    onInstrumentChange.accept(getIndex(), b);
                }
            });
            MenuItem split = new MenuItem("Split by range");
            split.setOnAction(e -> {
                if (getIndex() >= 0) {
                    onSplit.accept(getIndex());
                }
            });
            menu = new ContextMenu(split);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox controls = new HBox(8, mute, solo, spacer, instrument);
            controls.setAlignment(Pos.CENTER_LEFT);
            row = new VBox(4, name, controls);
            row.setMinWidth(0);
            row.prefWidthProperty().bind(tracks.widthProperty().subtract(28));
            setMaxWidth(Double.MAX_VALUE);
        }

        @Override
        protected void updateItem(Track track, boolean empty) {
            super.updateItem(track, empty);
            if (empty || track == null) {
                setGraphic(null);
                setContextMenu(null);
                return;
            }
            name.setText(track.name());
            name.setTooltip(new Tooltip(track.name()));
            syncing = true;
            instrument.setValue(track.instrument());
            mute.setSelected(muted.contains(getIndex()));
            solo.setSelected(soloed.contains(getIndex()));
            syncing = false;
            setGraphic(row);
            setContextMenu(menu);
        }

        private CheckBox toggleBox(String text, String tip, Set<Integer> set) {
            CheckBox box = new CheckBox(text);
            box.setTooltip(new Tooltip(tip));
            box.setMinWidth(CheckBox.USE_PREF_SIZE);
            box.selectedProperty().addListener((o, a, b) -> {
                if (!syncing && getIndex() >= 0) {
                    toggle(set, getIndex(), b);
                }
            });
            return box;
        }
    }

    private static final class InstrumentCell extends ListCell<Instrument> {
        @Override
        protected void updateItem(Instrument item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            setGraphic(new Circle(5, Color.web(item.color)));
            setGraphicTextGap(8);
            String s = item.name().toLowerCase().replace('_', ' ');
            setText(Character.toUpperCase(s.charAt(0)) + s.substring(1));
        }
    }
}

package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

public class TrackSidebar extends VBox {
    private final ListView<Track> tracks = new ListView<>();
    private BiConsumer<Integer, Instrument> onInstrumentChange = (i, instrument) -> {};
    private IntConsumer onSplit = i -> {};

    public TrackSidebar() {
        getStyleClass().add("sidebar");
        setPrefWidth(240);
        Label header = new Label("Tracks");
        header.getStyleClass().add("sidebar-header");
        tracks.getStyleClass().add("track-list");
        tracks.setCellFactory(list -> new TrackCell());
        VBox.setVgrow(tracks, Priority.ALWAYS);
        getChildren().addAll(header, tracks);
    }

    public void setSong(Song song) {
        tracks.getItems().setAll(song.tracks());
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
        private final HBox row;
        private final ContextMenu menu;
        private boolean syncing;

        TrackCell() {
            name.getStyleClass().add("track-name");
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            instrument.getItems().setAll(Instrument.values());
            instrument.getStyleClass().add("instrument-select");
            instrument.setButtonCell(new InstrumentCell());
            instrument.setCellFactory(list -> new InstrumentCell());
            instrument.setMinWidth(120);
            instrument.setPrefWidth(120);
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
            row = new HBox(8, name, instrument);
            row.setAlignment(Pos.CENTER_LEFT);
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
            syncing = true;
            instrument.setValue(track.instrument());
            syncing = false;
            setGraphic(row);
            setContextMenu(menu);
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

package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

public class TrackSidebar extends VBox {
    private final ListView<Track> tracks = new ListView<>();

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

    private static final class TrackCell extends ListCell<Track> {
        @Override
        protected void updateItem(Track track, boolean empty) {
            super.updateItem(track, empty);
            if (empty || track == null) {
                setGraphic(null);
                return;
            }
            Circle dot = new Circle(5, Color.web(track.instrument().color));
            Label name = new Label(track.name());
            name.getStyleClass().add("track-name");
            Label instrument = new Label(label(track.instrument()));
            instrument.getStyleClass().add("track-instrument");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(8, dot, name, spacer, instrument);
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
        }

        private String label(Instrument instrument) {
            String s = instrument.name().toLowerCase().replace('_', ' ');
            return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }
    }
}

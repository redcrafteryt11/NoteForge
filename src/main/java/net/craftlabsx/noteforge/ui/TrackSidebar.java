package net.craftlabsx.noteforge.ui;

import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class TrackSidebar extends VBox {
    public TrackSidebar() {
        getStyleClass().add("sidebar");
        setPrefWidth(240);
        Label header = new Label("Tracks");
        header.getStyleClass().add("sidebar-header");
        ListView<String> tracks = new ListView<>();
        tracks.getStyleClass().add("track-list");
        VBox.setVgrow(tracks, Priority.ALWAYS);
        getChildren().addAll(header, tracks);
    }
}

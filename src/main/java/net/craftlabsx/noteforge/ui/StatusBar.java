package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class StatusBar extends HBox {
    private final Label tempo = new Label("Tempo 120");

    public StatusBar() {
        getStyleClass().add("status-bar");
        setAlignment(Pos.CENTER_LEFT);
        Label status = new Label("Ready");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label position = new Label("Bar 1.1.0");
        tempo.getStyleClass().add("status-item");
        position.getStyleClass().add("status-item");
        getChildren().addAll(status, spacer, tempo, position);
    }

    public void setTempo(int bpm) {
        tempo.setText("Tempo " + bpm);
    }
}

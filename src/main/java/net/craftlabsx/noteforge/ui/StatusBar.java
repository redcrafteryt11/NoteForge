package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class StatusBar extends HBox {
    private final Label status = new Label("Ready");
    private final Label tempo = new Label("Tempo 120");
    private final Label position = new Label("Bar 1.1.0");

    public StatusBar() {
        getStyleClass().add("status-bar");
        setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        tempo.getStyleClass().add("status-item");
        position.getStyleClass().add("status-item");
        getChildren().addAll(status, spacer, tempo, position);
    }

    public void setStatus(String text) {
        status.setText(text);
    }

    public void setTempo(int bpm) {
        tempo.setText("Tempo " + bpm);
    }

    public void setPosition(int bar, int beat, int tick) {
        position.setText("Bar " + bar + "." + beat + "." + tick);
    }
}

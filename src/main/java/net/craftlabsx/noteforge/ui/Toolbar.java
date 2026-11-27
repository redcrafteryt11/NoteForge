package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class Toolbar extends HBox {
    private final Button open = button("Open");

    public Toolbar() {
        getStyleClass().add("toolbar");
        setAlignment(Pos.CENTER_LEFT);
        Label logo = new Label("NoteForge");
        logo.getStyleClass().add("logo");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        getChildren().addAll(logo, spacer, open, button("Export"), play());
    }

    public void setOnOpen(Runnable action) {
        open.setOnAction(e -> action.run());
    }

    private Button button(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("tool-button");
        return b;
    }

    private Button play() {
        Button b = new Button("▶");
        b.getStyleClass().addAll("tool-button", "play-button");
        return b;
    }
}

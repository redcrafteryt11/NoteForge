package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import org.kordamp.ikonli.javafx.FontIcon;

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
        FontIcon icon = new FontIcon("mdi2p-play");
        icon.setIconSize(16);
        icon.setIconColor(Color.web("#242622"));
        Button b = new Button();
        b.setGraphic(icon);
        b.getStyleClass().addAll("tool-button", "play-button");
        return b;
    }
}

package net.craftlabsx.noteforge.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import org.kordamp.ikonli.javafx.FontIcon;

public class Toolbar extends HBox {
    private final Button open = button("Open");
    private final MenuButton export = new MenuButton("Export");
    private final FontIcon playIcon = icon("mdi2p-play", "#242622");
    private Runnable onPlayPause = () -> {};
    private Runnable onStop = () -> {};
    private Runnable onExportNbs = () -> {};
    private Runnable onExportSchem = () -> {};
    private Runnable onExportLitematic = () -> {};
    private Runnable onExportDebug = () -> {};
    private Runnable onExportFold = () -> {};
    private Runnable onExportVelocity = () -> {};

    public Toolbar() {
        getStyleClass().add("toolbar");
        setAlignment(Pos.CENTER_LEFT);
        Label logo = new Label("NoteForge");
        logo.getStyleClass().add("logo");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        export.getStyleClass().add("tool-button");
        MenuItem nbs = new MenuItem("Note Block Studio (.nbs)");
        nbs.setOnAction(e -> onExportNbs.run());
        MenuItem schem = new MenuItem("WorldEdit (.schem)");
        schem.setOnAction(e -> onExportSchem.run());
        MenuItem litematic = new MenuItem("Litematica (.litematic)");
        litematic.setOnAction(e -> onExportLitematic.run());
        MenuItem debug = new MenuItem("Debug test (.schem)");
        debug.setOnAction(e -> onExportDebug.run());
        MenuItem fold = new MenuItem("Debug fold (.schem)");
        fold.setOnAction(e -> onExportFold.run());
        MenuItem velocity = new MenuItem("Debug velocity (.schem)");
        velocity.setOnAction(e -> onExportVelocity.run());
        export.getItems().addAll(nbs, schem, litematic, debug, fold, velocity);

        Button playButton = new Button();
        playButton.setGraphic(playIcon);
        playButton.getStyleClass().addAll("tool-button", "play-button");
        playButton.setOnAction(e -> onPlayPause.run());

        Button stopButton = new Button();
        stopButton.setGraphic(icon("mdi2s-stop", "#E6E4D9"));
        stopButton.getStyleClass().add("tool-button");
        stopButton.setOnAction(e -> onStop.run());

        getChildren().addAll(logo, spacer, open, export, playButton, stopButton);
    }

    public void setOnOpen(Runnable action) {
        open.setOnAction(e -> action.run());
    }

    public void setOnPlayPause(Runnable action) {
        this.onPlayPause = action;
    }

    public void setOnStop(Runnable action) {
        this.onStop = action;
    }

    public void setOnExportNbs(Runnable action) {
        this.onExportNbs = action;
    }

    public void setOnExportSchem(Runnable action) {
        this.onExportSchem = action;
    }

    public void setOnExportLitematic(Runnable action) {
        this.onExportLitematic = action;
    }

    public void setOnExportDebug(Runnable action) {
        this.onExportDebug = action;
    }

    public void setOnExportFold(Runnable action) {
        this.onExportFold = action;
    }

    public void setOnExportVelocity(Runnable action) {
        this.onExportVelocity = action;
    }

    public void setPlaying(boolean playing) {
        playIcon.setIconLiteral(playing ? "mdi2p-pause" : "mdi2p-play");
    }

    private Button button(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("tool-button");
        return b;
    }

    private FontIcon icon(String literal, String color) {
        FontIcon fontIcon = new FontIcon(literal);
        fontIcon.setIconSize(16);
        fontIcon.setIconColor(Color.web(color));
        return fontIcon;
    }
}

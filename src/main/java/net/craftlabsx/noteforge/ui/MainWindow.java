package net.craftlabsx.noteforge.ui;

import javafx.scene.layout.BorderPane;

public class MainWindow extends BorderPane {
    public MainWindow() {
        getStyleClass().add("main-window");
        setTop(new Toolbar());
        setLeft(new TrackSidebar());
        setCenter(new PianoRoll());
        setBottom(new StatusBar());
    }
}

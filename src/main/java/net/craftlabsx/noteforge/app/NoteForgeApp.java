package net.craftlabsx.noteforge.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import net.craftlabsx.noteforge.ui.MainWindow;

public class NoteForgeApp extends Application {
    @Override
    public void start(Stage stage) {
        Scene scene = new Scene(new MainWindow(), 1600, 900);
        scene.getStylesheets().add(getClass().getResource("/net/craftlabsx/noteforge/ui/noteforge.css").toExternalForm());
        stage.setTitle("NoteForge");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }
}

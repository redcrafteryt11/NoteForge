package net.craftlabsx.noteforge.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import net.craftlabsx.noteforge.ui.MainWindow;

import java.io.File;
import java.util.List;

public class NoteForgeApp extends Application {
    private MainWindow root;

    @Override
    public void start(Stage stage) {
        root = new MainWindow();
        Scene scene = new Scene(root, 1600, 900);
        scene.getStylesheets().add(getClass().getResource("/net/craftlabsx/noteforge/ui/noteforge.css").toExternalForm());
        stage.setTitle("NoteForge");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
        List<String> args = getParameters().getRaw();
        if (!args.isEmpty()) {
            root.load(new File(args.get(0)));
        }
    }

    @Override
    public void stop() {
        if (root != null) {
            root.close();
        }
    }
}

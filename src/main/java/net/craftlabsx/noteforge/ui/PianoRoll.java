package net.craftlabsx.noteforge.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

public class PianoRoll extends Region {
    private static final double KEY_WIDTH = 64;
    private static final double ROW_HEIGHT = 18;
    private static final double BEAT_WIDTH = 48;
    private static final int BEATS_PER_BAR = 4;
    private static final Color SURFACE = Color.web("#2C302B");
    private static final Color PANEL = Color.web("#333831");
    private static final Color LINES = Color.web("#484E45");
    private static final Color BAR_LINE = Color.web("#E6E4D9", 0.25);

    private final Canvas canvas = new Canvas();

    public PianoRoll() {
        getStyleClass().add("piano-roll");
        getChildren().add(canvas);
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        canvas.widthProperty().addListener((o, a, b) -> draw());
        canvas.heightProperty().addListener((o, a, b) -> draw());
    }

    private void draw() {
        double w = getWidth();
        double h = getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        g.setFill(SURFACE);
        g.fillRect(0, 0, w, h);
        g.setLineWidth(1);
        g.setStroke(LINES);
        for (double y = 0; y <= h; y += ROW_HEIGHT) {
            g.strokeLine(KEY_WIDTH, snap(y), w, snap(y));
        }
        int col = 0;
        for (double x = KEY_WIDTH; x <= w; x += BEAT_WIDTH, col++) {
            g.setStroke(col % BEATS_PER_BAR == 0 ? BAR_LINE : LINES);
            g.strokeLine(snap(x), 0, snap(x), h);
        }
        g.setFill(PANEL);
        g.fillRect(0, 0, KEY_WIDTH, h);
        g.setStroke(LINES);
        for (double y = 0; y <= h; y += ROW_HEIGHT) {
            g.strokeLine(0, snap(y), KEY_WIDTH, snap(y));
        }
        g.strokeLine(snap(KEY_WIDTH), 0, snap(KEY_WIDTH), h);
    }

    private double snap(double v) {
        return Math.floor(v) + 0.5;
    }

    @Override
    protected void layoutChildren() {
        canvas.relocate(0, 0);
    }
}

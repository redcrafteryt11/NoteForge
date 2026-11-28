package net.craftlabsx.noteforge.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

public class PianoRoll extends Region {
    private static final double KEY_WIDTH = 64;
    private static final double MIN_PX_PER_TICK = 0.002;
    private static final double MAX_PX_PER_TICK = 4.0;
    private static final Color SURFACE = Color.web("#2C302B");
    private static final Color LINES = Color.web("#484E45");
    private static final Color BAR_LINE = Color.web("#E6E4D9", 0.25);
    private static final Color NOTE_BORDER = Color.web("#E6E4D9", 0.35);
    private static final Color OUT_OF_RANGE = Color.web("#C87970");
    private static final Color WHITE_KEY = Color.web("#B4B6AA");
    private static final Color BLACK_KEY = Color.web("#242622");
    private static final Color PLAYHEAD = Color.web("#E6E4D9");

    private final Canvas canvas = new Canvas();
    private Song song;
    private double pxPerTick = 0.1;
    private double scrollX;
    private long maxTick;
    private int minPitch = 48;
    private int maxPitch = 84;
    private double playheadTick = -1;

    public PianoRoll() {
        getStyleClass().add("piano-roll");
        getChildren().add(canvas);
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        canvas.widthProperty().addListener((o, a, b) -> draw());
        canvas.heightProperty().addListener((o, a, b) -> draw());
        setOnScroll(this::onScroll);
    }

    public void setSong(Song song) {
        setSong(song, true);
    }

    public void setSong(Song song, boolean resetView) {
        this.song = song;
        measure();
        if (resetView) {
            pxPerTick = song.ticksPerQuarter() > 0 ? 48.0 / song.ticksPerQuarter() : 0.1;
            scrollX = 0;
        } else {
            scrollX = clampScroll(scrollX);
        }
        draw();
    }

    private void measure() {
        int lo = 127, hi = 0;
        long end = 0;
        boolean any = false;
        for (Track t : song.tracks()) {
            for (Note n : t.notes()) {
                lo = Math.min(lo, n.pitch());
                hi = Math.max(hi, n.pitch());
                end = Math.max(end, n.tick() + n.length());
                any = true;
            }
        }
        if (!any) {
            lo = 48;
            hi = 84;
        }
        minPitch = Math.max(0, lo - 2);
        maxPitch = Math.min(127, hi + 2);
        maxTick = end;
    }

    private void onScroll(ScrollEvent e) {
        if (e.isControlDown()) {
            double tick = (e.getX() - KEY_WIDTH + scrollX) / pxPerTick;
            double factor = e.getDeltaY() > 0 ? 1.1 : 1 / 1.1;
            pxPerTick = clamp(pxPerTick * factor, MIN_PX_PER_TICK, MAX_PX_PER_TICK);
            scrollX = clampScroll(tick * pxPerTick - (e.getX() - KEY_WIDTH));
        } else {
            double delta = e.getDeltaX() != 0 ? e.getDeltaX() : e.getDeltaY();
            scrollX = clampScroll(scrollX - delta);
        }
        draw();
        e.consume();
    }

    public void setPlayhead(double tick) {
        playheadTick = tick;
        follow();
        draw();
    }

    private void follow() {
        if (playheadTick < 0) {
            return;
        }
        double x = KEY_WIDTH + playheadTick * pxPerTick - scrollX;
        if (x > getWidth() || x < KEY_WIDTH) {
            scrollX = clampScroll(playheadTick * pxPerTick - (getWidth() - KEY_WIDTH) * 0.1);
        }
    }

    private double clampScroll(double v) {
        double max = Math.max(0, maxTick * pxPerTick - (getWidth() - KEY_WIDTH));
        return clamp(v, 0, max);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private double rowHeight() {
        return getHeight() / (maxPitch - minPitch + 1);
    }

    private double pitchY(int pitch) {
        return (maxPitch - pitch) * rowHeight();
    }

    private double snap(double v) {
        return Math.floor(v) + 0.5;
    }

    private void draw() {
        double w = getWidth();
        double h = getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        g.setFill(SURFACE);
        g.fillRect(0, 0, w, h);
        drawGrid(g, w, h);
        drawNotes(g, w, h);
        drawPlayhead(g, w, h);
        drawKeys(g, h);
    }

    private void drawPlayhead(GraphicsContext g, double w, double h) {
        if (playheadTick < 0) {
            return;
        }
        double x = KEY_WIDTH + playheadTick * pxPerTick - scrollX;
        if (x < KEY_WIDTH || x > w) {
            return;
        }
        g.setStroke(PLAYHEAD);
        g.setLineWidth(1);
        g.strokeLine(snap(x), 0, snap(x), h);
    }

    private void drawGrid(GraphicsContext g, double w, double h) {
        double rh = rowHeight();
        int rows = maxPitch - minPitch + 1;
        g.setLineWidth(1);
        g.setStroke(LINES);
        for (int i = 0; i <= rows; i++) {
            double y = snap(i * rh);
            g.strokeLine(KEY_WIDTH, y, w, y);
        }
        double beatPx = (song != null ? song.ticksPerQuarter() * pxPerTick : 48);
        if (beatPx <= 0) {
            return;
        }
        long firstBeat = (long) Math.floor(scrollX / beatPx);
        for (long beat = Math.max(0, firstBeat); ; beat++) {
            double x = KEY_WIDTH + beat * beatPx - scrollX;
            if (x > w) {
                break;
            }
            if (x >= KEY_WIDTH) {
                g.setStroke(beat % 4 == 0 ? BAR_LINE : LINES);
                g.strokeLine(snap(x), 0, snap(x), h);
            }
        }
    }

    private void drawNotes(GraphicsContext g, double w, double h) {
        if (song == null) {
            return;
        }
        double rh = rowHeight();
        for (Track t : song.tracks()) {
            Instrument instrument = t.instrument();
            Color fill = Color.web(instrument.color);
            Color dimFill = fill.deriveColor(0, 1, 1, 0.4);
            for (Note n : t.notes()) {
                double x = KEY_WIDTH + n.tick() * pxPerTick - scrollX;
                double nw = Math.max(1, n.length() * pxPerTick);
                if (x + nw < KEY_WIDTH || x > w) {
                    continue;
                }
                double y = pitchY(n.pitch());
                boolean inRange = instrument.inRange(n.pitch());
                g.setFill(inRange ? fill : dimFill);
                g.fillRect(x, y, nw, rh);
                if (rh > 2 && nw > 2) {
                    if (inRange) {
                        g.setLineWidth(1);
                        g.setStroke(NOTE_BORDER);
                        g.strokeRect(x + 0.5, y + 0.5, nw - 1, rh - 1);
                    } else {
                        g.setLineWidth(2);
                        g.setStroke(OUT_OF_RANGE);
                        g.strokeRect(x + 1, y + 1, nw - 2, rh - 2);
                    }
                }
            }
        }
    }

    private void drawKeys(GraphicsContext g, double h) {
        double rh = rowHeight();
        g.setFill(WHITE_KEY);
        g.fillRect(0, 0, KEY_WIDTH, h);
        for (int p = minPitch; p <= maxPitch; p++) {
            double y = pitchY(p);
            if (isBlackKey(p)) {
                g.setFill(BLACK_KEY);
                g.fillRect(0, y, KEY_WIDTH, rh);
            } else if (p % 12 == 0 && rh >= 9) {
                g.setFill(BLACK_KEY);
                g.fillText("C" + (p / 12 - 1), 8, y + rh - 3);
            }
        }
        g.setLineWidth(1);
        g.setStroke(LINES);
        int rows = maxPitch - minPitch + 1;
        for (int i = 0; i <= rows; i++) {
            double y = snap(i * rh);
            g.strokeLine(0, y, KEY_WIDTH, y);
        }
        g.strokeLine(snap(KEY_WIDTH), 0, snap(KEY_WIDTH), h);
    }

    private boolean isBlackKey(int pitch) {
        return switch (pitch % 12) {
            case 1, 3, 6, 8, 10 -> true;
            default -> false;
        };
    }
}

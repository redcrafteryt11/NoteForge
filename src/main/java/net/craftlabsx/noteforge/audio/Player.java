package net.craftlabsx.noteforge.audio;

import javafx.animation.AnimationTimer;
import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Note;
import net.craftlabsx.noteforge.model.Song;
import net.craftlabsx.noteforge.model.Track;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public class Player {
    private record Event(double timeMs, boolean on, int track, Instrument instrument, int pitch, int velocity) {}

    private final SoundEngine engine;
    private final List<Event> events = new ArrayList<>();
    private final List<Event> sounding = new ArrayList<>();
    private Set<Integer> silent = Set.of();
    private double msPerTick = 1;
    private double durationMs;
    private double positionMs;
    private int nextIndex;
    private boolean playing;
    private long lastNanos = -1;
    private AnimationTimer timer;
    private DoubleConsumer onTick = t -> {};
    private Consumer<Boolean> onState = p -> {};

    public Player(SoundEngine engine) {
        this.engine = engine;
    }

    public void setOnTick(DoubleConsumer onTick) {
        this.onTick = onTick;
    }

    public void setOnState(Consumer<Boolean> onState) {
        this.onState = onState;
    }

    public void setSong(Song song) {
        boolean wasPlaying = playing;
        pauseInternal();
        events.clear();
        msPerTick = song.ticksPerQuarter() > 0 && song.tempo() > 0
                ? 60000.0 / ((double) song.tempo() * song.ticksPerQuarter()) : 1;
        double end = 0;
        for (int i = 0; i < song.tracks().size(); i++) {
            Track track = song.tracks().get(i);
            for (Note note : track.notes()) {
                double on = note.tick() * msPerTick;
                double off = (note.tick() + note.length()) * msPerTick;
                events.add(new Event(on, true, i, track.instrument(), note.pitch(), note.velocity()));
                events.add(new Event(off, false, i, track.instrument(), note.pitch(), note.velocity()));
                end = Math.max(end, off);
            }
        }
        events.sort((a, b) -> {
            int c = Double.compare(a.timeMs(), b.timeMs());
            return c != 0 ? c : Boolean.compare(a.on(), b.on());
        });
        durationMs = end;
        seekMs(positionMs > durationMs ? 0 : positionMs);
        if (wasPlaying) {
            play();
        }
    }

    public void setSilent(Set<Integer> tracks) {
        silent = Set.copyOf(tracks);
        sounding.removeIf(e -> {
            if (!silent.contains(e.track())) {
                return false;
            }
            engine.noteOff(e.instrument(), e.pitch());
            return true;
        });
    }

    public void play() {
        if (playing || events.isEmpty()) {
            return;
        }
        playing = true;
        lastNanos = -1;
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                advance(now);
            }
        };
        timer.start();
        onState.accept(true);
    }

    public void pause() {
        if (!playing) {
            return;
        }
        pauseInternal();
        onState.accept(false);
    }

    public void stop() {
        pauseInternal();
        seekMs(0);
        onState.accept(false);
    }

    public void toggle() {
        if (playing) {
            pause();
        } else {
            play();
        }
    }

    public void close() {
        pauseInternal();
        engine.close();
    }

    private void pauseInternal() {
        playing = false;
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        engine.stopAll();
        sounding.clear();
    }

    void advance(long now) {
        if (lastNanos < 0) {
            lastNanos = now;
            return;
        }
        positionMs += (now - lastNanos) / 1_000_000.0;
        lastNanos = now;
        while (nextIndex < events.size() && events.get(nextIndex).timeMs() <= positionMs) {
            Event e = events.get(nextIndex++);
            if (!e.on()) {
                engine.noteOff(e.instrument(), e.pitch());
                sounding.removeIf(s -> s.track() == e.track() && s.pitch() == e.pitch());
            } else if (!silent.contains(e.track())) {
                engine.noteOn(e.instrument(), e.pitch(), e.velocity());
                sounding.add(e);
            }
        }
        if (positionMs >= durationMs) {
            pauseInternal();
            seekMs(0);
            onState.accept(false);
            return;
        }
        onTick.accept(positionMs / msPerTick);
    }

    private void seekMs(double ms) {
        positionMs = Math.max(0, ms);
        nextIndex = 0;
        while (nextIndex < events.size() && events.get(nextIndex).timeMs() < positionMs) {
            nextIndex++;
        }
        onTick.accept(positionMs / msPerTick);
    }
}

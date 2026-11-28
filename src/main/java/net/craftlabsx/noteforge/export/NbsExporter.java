package net.craftlabsx.noteforge.export;

import net.craftlabsx.noteforge.model.Instrument;
import net.craftlabsx.noteforge.model.Song;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class NbsExporter {
    private static final int TEMPO = 2000;

    private NbsExporter() {}

    public static void export(Song song, File file, String songName, String importName) throws IOException {
        NoteLayout.Result layout = NoteLayout.build(song, 20);
        List<NoteLayout.Layer> layers = layout.layers();

        boolean trumpet = false;
        TreeMap<Integer, TreeMap<Integer, int[]>> grid = new TreeMap<>();
        for (int i = 0; i < layers.size(); i++) {
            for (Map.Entry<Integer, NoteLayout.Placed> e : layers.get(i).notes().entrySet()) {
                NoteLayout.Placed p = e.getValue();
                if (p.instrument() == Instrument.TRUMPET) {
                    trumpet = true;
                }
                grid.computeIfAbsent(e.getKey(), k -> new TreeMap<>())
                        .put(i, new int[]{nbsInstrument(p.instrument()), p.note() + 33, p.velocity()});
            }
        }

        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file))) {
            writeShort(out, 0);
            out.write(trumpet ? 6 : 5);
            out.write(trumpet ? 17 : 16);
            writeShort(out, layout.maxTick());
            writeShort(out, layers.size());
            writeString(out, songName);
            writeString(out, "");
            writeString(out, "");
            writeString(out, "");
            writeShort(out, TEMPO);
            out.write(0);
            out.write(0);
            out.write(4);
            writeInt(out, 0);
            writeInt(out, 0);
            writeInt(out, 0);
            writeInt(out, 0);
            writeInt(out, 0);
            writeString(out, importName);
            out.write(0);
            out.write(0);
            writeShort(out, 0);

            int prevTick = -1;
            for (Map.Entry<Integer, TreeMap<Integer, int[]>> tickEntry : grid.entrySet()) {
                writeShort(out, tickEntry.getKey() - prevTick);
                prevTick = tickEntry.getKey();
                int prevLayer = -1;
                for (Map.Entry<Integer, int[]> layerEntry : tickEntry.getValue().entrySet()) {
                    writeShort(out, layerEntry.getKey() - prevLayer);
                    prevLayer = layerEntry.getKey();
                    int[] note = layerEntry.getValue();
                    out.write(note[0]);
                    out.write(note[1]);
                    out.write(note[2]);
                    out.write(100);
                    writeShort(out, 0);
                }
                writeShort(out, 0);
            }
            writeShort(out, 0);

            for (NoteLayout.Layer layer : layers) {
                writeString(out, layer.name());
                out.write(0);
                out.write(100);
                out.write(100);
            }

            out.write(0);
        }
    }

    private static int nbsInstrument(Instrument instrument) {
        return switch (instrument) {
            case HARP -> 0;
            case BASS -> 1;
            case BASEDRUM -> 2;
            case SNARE -> 3;
            case HAT -> 4;
            case GUITAR -> 5;
            case FLUTE -> 6;
            case BELL -> 7;
            case CHIME -> 8;
            case XYLOPHONE -> 9;
            case IRON_XYLOPHONE -> 10;
            case COW_BELL -> 11;
            case DIDGERIDOO -> 12;
            case BIT -> 13;
            case BANJO -> 14;
            case PLING -> 15;
            case TRUMPET -> 16;
        };
    }

    private static void writeShort(OutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }

    private static void writeInt(OutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
        out.write((v >> 16) & 0xFF);
        out.write((v >> 24) & 0xFF);
    }

    private static void writeString(OutputStream out, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.ISO_8859_1);
        writeInt(out, bytes.length);
        out.write(bytes);
    }
}

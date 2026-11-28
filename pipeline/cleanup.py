from midi_out import Note


def cleanup(notes, min_duration=0.05, min_velocity=8):
    kept = [n for n in notes if (n.end - n.start) >= min_duration and n.velocity >= min_velocity]
    kept.sort(key=lambda n: (n.pitch, n.start))

    merged = []
    for note in kept:
        last = merged[-1] if merged else None
        if last and last.pitch == note.pitch and note.start - last.end < 0.03:
            merged[-1] = Note(last.start, max(last.end, note.end), note.pitch, max(last.velocity, note.velocity))
        else:
            merged.append(note)

    merged.sort(key=lambda n: n.start)
    return merged

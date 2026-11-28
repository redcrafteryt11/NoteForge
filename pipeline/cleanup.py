from midi_out import Note

MIN_DURATION = 0.08
MIN_VELOCITY = 20
OVERLAP_SEMITONES = 1
OVERLAP_RATIO = 0.5


def cleanup(notes, min_duration=MIN_DURATION, min_velocity=MIN_VELOCITY, overlap=False):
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
    return drop_overlaps(merged) if overlap else merged


def drop_overlaps(notes):
    return [n for n in notes if not any(_masks(o, n) for o in notes if o is not n)]


def _masks(other, note):
    if not 0 < abs(other.pitch - note.pitch) <= OVERLAP_SEMITONES:
        return False
    if (other.velocity, other.end - other.start) <= (note.velocity, note.end - note.start):
        return False
    shared = min(other.end, note.end) - max(other.start, note.start)
    return shared >= OVERLAP_RATIO * (note.end - note.start)

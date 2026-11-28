from dataclasses import dataclass, field
from typing import List

import pretty_midi


@dataclass
class Note:
    start: float
    end: float
    pitch: int
    velocity: int = 100


@dataclass
class Track:
    name: str
    notes: List[Note] = field(default_factory=list)
    is_drum: bool = False


def write_midi(path, tracks, tempo):
    pm = pretty_midi.PrettyMIDI(initial_tempo=float(tempo))
    for track in tracks:
        instrument = pretty_midi.Instrument(program=0, is_drum=track.is_drum, name=track.name)
        for note in track.notes:
            start = float(note.start)
            end = float(max(note.end, start + 0.01))
            velocity = int(max(1, min(127, note.velocity)))
            pitch = int(max(0, min(127, note.pitch)))
            instrument.notes.append(pretty_midi.Note(velocity=velocity, pitch=pitch, start=start, end=end))
        pm.instruments.append(instrument)
    pm.write(str(path))

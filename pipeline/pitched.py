from basic_pitch import ICASSP_2022_MODEL_PATH
from basic_pitch.inference import predict

from midi_out import Note


def _freq(pitch):
    return 440.0 * (2.0 ** ((pitch - 69) / 12.0))


def transcribe_pitched(wav_path, min_pitch=0, max_pitch=127):
    minimum = _freq(min_pitch) if min_pitch > 0 else None
    maximum = _freq(max_pitch) if max_pitch < 127 else None
    _, _, note_events = predict(
        str(wav_path), ICASSP_2022_MODEL_PATH,
        minimum_frequency=minimum, maximum_frequency=maximum)
    notes = []
    for event in note_events:
        start, end, pitch, amplitude = event[0], event[1], event[2], event[3]
        if min_pitch <= pitch <= max_pitch:
            velocity = int(max(1, min(127, round(amplitude * 127.0))))
            notes.append(Note(float(start), float(end), int(pitch), velocity))
    return notes

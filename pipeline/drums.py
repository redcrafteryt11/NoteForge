import librosa
import numpy as np

from midi_out import Note

KICK = 36
SNARE = 38
HIHAT = 42


def transcribe_drums(wav_path):
    audio, sample_rate = librosa.load(wav_path, sr=44100, mono=True)
    onsets = librosa.onset.onset_detect(y=audio, sr=sample_rate, units="time", backtrack=True)
    window = int(0.03 * sample_rate)

    notes = []
    for onset in onsets:
        start = int(onset * sample_rate)
        segment = audio[start:start + window]
        if len(segment) < 16:
            continue
        spectrum = np.abs(np.fft.rfft(segment * np.hanning(len(segment))))
        freqs = np.fft.rfftfreq(len(segment), 1.0 / sample_rate)
        low = spectrum[freqs < 150].sum()
        mid = spectrum[(freqs >= 150) & (freqs < 2000)].sum()
        high = spectrum[freqs >= 6000].sum()
        total = low + mid + high + 1e-9
        if low / total > 0.5:
            pitch = KICK
        elif high / total > 0.35:
            pitch = HIHAT
        else:
            pitch = SNARE
        velocity = int(np.clip(np.sqrt(np.mean(segment ** 2)) * 400.0, 1, 127))
        notes.append(Note(float(onset), float(onset) + 0.05, pitch, velocity))
    return notes

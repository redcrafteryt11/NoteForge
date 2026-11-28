import librosa
import numpy as np


def tempo(wav_path):
    audio, sample_rate = librosa.load(wav_path, sr=44100, mono=True)
    bpm, _ = librosa.beat.beat_track(y=audio, sr=sample_rate)
    bpm = float(np.atleast_1d(bpm)[0])
    return bpm if bpm > 0 else 120.0

import librosa
import numpy as np
import torch
import torchcrepe

from midi_out import Note


def transcribe_vocals(wav_path, device):
    sample_rate = 16000
    audio, _ = librosa.load(wav_path, sr=sample_rate, mono=True)
    tensor = torch.tensor(audio, dtype=torch.float32).unsqueeze(0)
    hop = 160
    pitch, periodicity = torchcrepe.predict(
        tensor, sample_rate, hop, 50.0, 1100.0,
        model="full", batch_size=512, device=device, return_periodicity=True)
    pitch = pitch.squeeze(0).cpu().numpy()
    periodicity = periodicity.squeeze(0).cpu().numpy()

    voiced = periodicity > 0.5
    midi = 69.0 + 12.0 * np.log2(np.maximum(pitch, 1e-6) / 440.0)
    midi = np.round(midi)
    frame = hop / sample_rate

    notes = []
    i = 0
    n = len(midi)
    while i < n:
        if not voiced[i]:
            i += 1
            continue
        j = i
        while j < n and voiced[j] and abs(midi[j] - midi[i]) < 1.0:
            j += 1
        pitch_value = int(np.clip(np.median(midi[i:j]), 0, 127))
        velocity = int(np.clip(np.median(periodicity[i:j]) * 127.0, 1, 127))
        notes.append(Note(i * frame, j * frame, pitch_value, velocity))
        i = j
    return notes

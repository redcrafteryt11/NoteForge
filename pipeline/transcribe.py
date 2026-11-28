import argparse
import subprocess
from pathlib import Path

import torch

import beats
import cleanup
import drums
import pitched
import separate
import vocals
from midi_out import Track, write_midi
from progress import progress


def to_wav(input_path, out_dir):
    wav = Path(out_dir) / "input_44100.wav"
    subprocess.run(
        ["ffmpeg", "-y", "-i", str(input_path), "-ar", "44100", "-ac", "2", str(wav)],
        check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return wav


def pick_device(choice):
    if choice == "cpu":
        return "cpu"
    if choice == "cuda":
        return "cuda"
    return "cuda" if torch.cuda.is_available() else "cpu"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("input")
    parser.add_argument("out_dir")
    parser.add_argument("--device", choices=["auto", "cpu", "cuda"], default="auto")
    parser.add_argument("--keep-stems", action="store_true")
    parser.add_argument("--vocal-model", default=separate.VOCAL_MODEL)
    parser.add_argument("--demucs-model", default=separate.DEMUCS_MODEL)
    args = parser.parse_args()

    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    device = pick_device(args.device)

    progress(5, "Converting to WAV")
    wav = to_wav(args.input, out_dir)

    progress(15, "Separating vocals")
    voc = separate.separate_vocals(wav, out_dir, args.vocal_model)

    progress(35, "Separating stems")
    stems = separate.separate_stems(voc["instrumental"] or wav, out_dir, args.demucs_model)
    stems["vocals"] = voc["vocals"]

    tracks = []

    progress(55, "Transcribing vocals")
    if stems["vocals"]:
        tracks.append(Track("Vocals", cleanup.cleanup(vocals.transcribe_vocals(stems["vocals"], device))))

    progress(68, "Transcribing bass")
    if stems["bass"]:
        tracks.append(Track("Bass", cleanup.cleanup(pitched.transcribe_pitched(stems["bass"], 28, 67))))

    progress(78, "Transcribing other")
    if stems["other"]:
        tracks.append(Track("Other", cleanup.cleanup(pitched.transcribe_pitched(stems["other"]))))

    progress(86, "Transcribing drums")
    if stems["drums"]:
        tracks.append(Track("Drums", cleanup.cleanup(drums.transcribe_drums(stems["drums"]), 0.0, 1), is_drum=True))

    progress(92, "Beat tracking")
    bpm = beats.tempo(wav)

    progress(96, "Cleanup")
    write_midi(out_dir / "output.mid", tracks, bpm)

    if not args.keep_stems:
        for path in [stems.get("vocals"), stems.get("drums"), stems.get("bass"), stems.get("other")]:
            if path and Path(path).exists():
                Path(path).unlink()

    progress(100, "Done")


if __name__ == "__main__":
    main()

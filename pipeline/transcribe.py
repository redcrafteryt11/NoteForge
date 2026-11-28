import argparse
import subprocess
import tempfile
import time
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


def start_vram_sampler():
    log = tempfile.TemporaryFile(mode="w+")
    try:
        proc = subprocess.Popen(
            ["nvidia-smi", "--query-gpu=memory.used", "--format=csv,noheader,nounits", "-l", "1"],
            stdout=log, stderr=subprocess.DEVNULL)
    except FileNotFoundError:
        proc = None
    return proc, log


def stop_vram_sampler(proc, log):
    if proc:
        proc.terminate()
        proc.wait()
    log.seek(0)
    samples = [int(line) for line in log.read().split() if line.isdigit()]
    log.close()
    return max(samples) if samples else None


def write_run_log(path, stages, peak, torch_peak):
    lines = [f"{start:.2f} {end:.2f} {name}" for name, start, end in stages]
    lines.append(f"peak_vram_mb {peak if peak is not None else 'n/a'}")
    lines.append(f"torch_peak_vram_mb {torch_peak:.0f}")
    Path(path).write_text("\n".join(lines) + "\n")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("input")
    parser.add_argument("out_dir")
    parser.add_argument("--device", choices=["auto", "cpu", "cuda"], default="auto")
    parser.add_argument("--keep-stems", action="store_true")
    parser.add_argument("--vocal-model", default=separate.VOCAL_MODEL)
    parser.add_argument("--demucs-model", default=separate.DEMUCS_MODEL)
    parser.add_argument("--vocal-source", choices=["roformer", "htdemucs"], default="roformer")
    args = parser.parse_args()

    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    device = pick_device(args.device)

    t0 = time.perf_counter()
    stages = []

    def stage(percent, name):
        now = time.perf_counter() - t0
        if stages:
            stages[-1][2] = now
        stages.append([name, now, now])
        progress(percent, name)

    sampler, sampler_log = start_vram_sampler()
    try:
        stage(5, "Converting to WAV")
        wav = to_wav(args.input, out_dir)

        if args.vocal_source == "roformer":
            stage(15, "Separating vocals")
            voc = separate.separate_vocals(wav, out_dir, args.vocal_model)
            stage(35, "Separating stems")
            stems = separate.separate_stems(voc["instrumental"] or wav, out_dir, args.demucs_model)
            stems["vocals"] = voc["vocals"]
        else:
            stage(35, "Separating stems")
            stems = separate.separate_stems(wav, out_dir, args.demucs_model)

        tracks = []

        stage(55, "Transcribing vocals")
        if stems["vocals"]:
            tracks.append(Track("Vocals", cleanup.cleanup(vocals.transcribe_vocals(stems["vocals"], device), min_velocity=1)))

        stage(68, "Transcribing bass")
        if stems["bass"]:
            tracks.append(Track("Bass", cleanup.cleanup(pitched.transcribe_pitched(stems["bass"], 28, 67))))

        stage(78, "Transcribing other")
        if stems["other"]:
            tracks.append(Track("Other", cleanup.cleanup(pitched.transcribe_pitched(stems["other"]), overlap=True)))

        stage(86, "Transcribing drums")
        if stems["drums"]:
            tracks.append(Track("Drums", cleanup.cleanup(drums.transcribe_drums(stems["drums"]), 0.0, 1), is_drum=True))

        stage(92, "Beat tracking")
        bpm = beats.tempo(wav)

        stage(96, "Cleanup")
        write_midi(out_dir / "output.mid", tracks, bpm)

        if not args.keep_stems:
            for path in [stems.get("vocals"), stems.get("drums"), stems.get("bass"), stems.get("other")]:
                if path and Path(path).exists():
                    Path(path).unlink()

        stage(100, "Done")
    finally:
        if stages:
            stages[-1][2] = time.perf_counter() - t0
        torch_peak = torch.cuda.max_memory_allocated() / 2**20 if torch.cuda.is_available() else 0
        write_run_log(out_dir / "run_out.txt", stages, stop_vram_sampler(sampler, sampler_log), torch_peak)


if __name__ == "__main__":
    main()

# NoteForge audio pipeline

Command line tool that turns a song into a MIDI file with separated tracks (Vocals, Bass, Other, Drums) plus the separated stems for checking. Step 1 is standalone, no NoteForge UI.

## Setup

Python 3.11 and ffmpeg on PATH are required.

```
cd pipeline
py -3.11 -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu124 --force-reinstall
```

The second line replaces the CPU torch that audio-separator pulls in with the CUDA 12.4 build, which fits the RTX 4060 (8 GB); it must run last so the CUDA build is not overwritten again. With a different NVIDIA GPU pick the matching CUDA build from https://pytorch.org. Without an NVIDIA GPU skip the second line and run on CPU.

The tool picks CUDA automatically and falls back to CPU when `torch.cuda.is_available()` is false. Force it with `--device cpu` or `--device cuda`. Separation needs the full GPU memory on 8 GB cards; lower the model segment size if it runs out.

## Usage

```
py -3.11 transcribe.py <input> <out_dir> [--device auto|cpu|cuda] [--keep-stems]
```

Input: WAV, MP3, FLAC, OGG, M4A (converted to 44.1 kHz WAV with ffmpeg first).

Output:
- `<out_dir>/output.mid` — tracks Vocals, Bass, Other, Drums (drums on channel 10), tempo from beat tracking
- `<out_dir>/stems/*.wav` — the separated stems, kept only with `--keep-stems`

Progress is printed as `PROGRESS <percent> <message>` lines so NoteForge can read them later.

## Stages

1. ffmpeg to 44.1 kHz WAV
2. Separation: BS-RoFormer for vocals, then htdemucs for drums/bass/other (via audio-separator)
3. Transcription: torchcrepe pitch for vocals, basic-pitch for bass (bass range) and other, onset + band-energy classification for drums
4. Beat tracking for the tempo (librosa)
5. Cleanup: drop very short and very quiet notes, merge duplicates

## Separation models

The separation models are configurable so a commercially licensed model can replace the defaults before any release:

- `separate.VOCAL_MODEL` / `--vocal-model` (default `model_bs_roformer_ep_317_sdr_12.9755.ckpt`)
- `separate.DEMUCS_MODEL` / `--demucs-model` (default `htdemucs.yaml`)

The default separation weights (htdemucs, BS-RoFormer) were trained on MUSDB18-HQ and are released for scientific / non-commercial use only. They are fine for this development tool but must be replaced with commercially cleared weights before selling NoteForge. See `LICENSES.md`.

## Known issues

- `peak_vram_mb` in `run_out.txt` is whole-GPU usage because `nvidia-smi --query-compute-apps` reports `[N/A]` per process under WDDM; switch to the `typeperf` counter `\GPU Process Memory(pid_<pid>_*)\Dedicated Usage` filtered by `os.getpid()`.

from pathlib import Path

from audio_separator.separator import Separator

VOCAL_MODEL = "model_bs_roformer_ep_317_sdr_12.9755.ckpt"
DEMUCS_MODEL = "htdemucs.yaml"


def _separator(out_dir):
    stems_dir = Path(out_dir) / "stems"
    stems_dir.mkdir(parents=True, exist_ok=True)
    models_dir = Path(out_dir) / "models"
    models_dir.mkdir(parents=True, exist_ok=True)
    return Separator(output_dir=str(stems_dir), output_format="WAV", model_file_dir=str(models_dir))


def _resolve(out_dir, files):
    stems_dir = Path(out_dir) / "stems"
    return [stems_dir / Path(f).name for f in (files or [])]


def _find(paths, keyword):
    for p in paths:
        if keyword.lower() in p.name.lower():
            return str(p)
    return None


def separate_vocals(wav_path, out_dir, vocal_model=VOCAL_MODEL):
    separator = _separator(out_dir)
    separator.load_model(model_filename=vocal_model)
    paths = _resolve(out_dir, separator.separate(str(wav_path)))
    return {"vocals": _find(paths, "vocals"), "instrumental": _find(paths, "instrumental")}


def separate_stems(audio_path, out_dir, demucs_model=DEMUCS_MODEL):
    separator = _separator(out_dir)
    separator.load_model(model_filename=demucs_model)
    paths = _resolve(out_dir, separator.separate(str(audio_path)))
    return {"drums": _find(paths, "drums"), "bass": _find(paths, "bass"), "other": _find(paths, "other"),
            "vocals": _find(paths, "vocals")}

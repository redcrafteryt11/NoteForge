# Pipeline licenses

Code and libraries are permissive. The only commercial blocker is the separation **model weights**.

| Component | License | Commercial |
|---|---|---|
| PyTorch | BSD-3-Clause | yes |
| ffmpeg (external tool, called as a subprocess) | LGPL-2.1+ | yes (LGPL build) |
| audio-separator (code) | MIT | yes |
| basic-pitch (code and model, Spotify) | Apache-2.0 | yes |
| torchcrepe / CREPE model | MIT (re-licensed without the research clause) | yes |
| RMVPE (not used; code Apache-2.0, ONNX MIT) | Apache-2.0 / MIT | yes |
| librosa | ISC | yes |
| soundfile / libsndfile | BSD / LGPL | yes |
| pretty_midi | MIT | yes |
| numpy / scipy | BSD | yes |
| onnxruntime | MIT | yes |
| **htdemucs weights** (Demucs) | scientific use only, trained on MUSDB18-HQ | **no** |
| **BS-RoFormer vocal weights** (viperx) | trained on MUSDB18-HQ | **no (risk)** |

Sources: Demucs weights are "provided only for scientific purposes" per facebookresearch/demucs; the weights inherit the non-commercial MUSDB18-HQ training data restriction (https://audioshake.ai/post/can-demucs-be-used-commercially-musdb18-model-weights-licensing). CREPE models are MIT via torchcrepe (Max Morrison) without the original research-use clause. basic-pitch is Apache-2.0 (Spotify).

Before selling NoteForge the separation weights must be resolved: a commercially licensed separation model, a paid API (e.g. AudioShake), weights trained on commercially cleared data, or letting the user supply their own model. Everything else in the pipeline is commercially safe.

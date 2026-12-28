#!/usr/bin/env python3
"""Synthesises the bell cue and iOS silence keeper used by Pugilistic Timer.

Requires ffmpeg to encode the compressed audio assets. The generated files are
checked in for both platforms so normal Android and Xcode builds do not need
Python or ffmpeg:

  Android: app/src/main/res/raw/            (bell.ogg, clapper.ogg)
  iPhone:  ios/PugilisticTimer/Resources/Sounds/
           (bell.m4a, clapper.m4a, plus silence.m4a used to keep the iOS
            AVAudioSession alive between cues in the background)

  bell.ogg / bell.m4a       - one metallic ring-bell strike
  clapper.ogg / clapper.m4a - one recorded wooden clapper strike (two are
                              played by the app)

The clapper and silence files are not synthesized here; this script only
rewrites the bell assets and the iOS silence asset.

Usage: python3 scripts/generate_sounds.py
"""

from __future__ import annotations

import math
import random
import shutil
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

SAMPLE_RATE = 44_100
PROJECT_ROOT = Path(__file__).resolve().parent.parent
OUTPUT_DIR = PROJECT_ROOT / "app" / "src" / "main" / "res" / "raw"
IOS_OUTPUT_DIR = PROJECT_ROOT / "ios" / "PugilisticTimer" / "Resources" / "Sounds"


def _fade(samples: list[float], fade_in_s: float, fade_out_s: float) -> None:
    """Applies short linear fades so the clips start and end without clicks."""
    fade_in = max(1, int(fade_in_s * SAMPLE_RATE))
    fade_out = max(1, int(fade_out_s * SAMPLE_RATE))
    for i in range(min(fade_in, len(samples))):
        samples[i] *= i / fade_in
    for i in range(min(fade_out, len(samples))):
        samples[-1 - i] *= i / fade_out


def _normalize(samples: list[float], peak: float = 0.9) -> list[float]:
    highest = max(abs(sample) for sample in samples) or 1.0
    scale = peak / highest
    return [sample * scale for sample in samples]


def _write_wave(path: Path, samples: list[float]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(SAMPLE_RATE)
        frames = b"".join(
            struct.pack("<h", int(max(-1.0, min(1.0, sample)) * 32_767))
            for sample in samples
        )
        handle.writeframes(frames)


def make_bell() -> list[float]:
    """A brass ring-bell strike built from slightly inharmonic partials.

    Two near-unison partials create the slow beating that makes a bell sound
    alive. Higher partials decay faster, like a real struck metal bell.
    """
    duration = 1.9
    frame_count = int(duration * SAMPLE_RATE)
    # (frequency Hz, amplitude, decay time constant s, phase offset rad)
    partials = [
        (880.0, 0.95, 0.75, 0.0),
        (884.0, 0.35, 0.65, 0.4),
        (1760.0, 0.45, 0.55, 0.9),
        (2428.8, 0.28, 0.40, 1.7),
        (2640.0, 0.20, 0.35, 0.2),
        (3700.0, 0.12, 0.22, 2.1),
        (4752.0, 0.08, 0.15, 0.6),
        (176.0, 0.10, 0.10, 0.0),  # low body thump underneath the strike
    ]
    rng = random.Random(1919)
    samples: list[float] = []
    previous_noise = 0.0

    for i in range(frame_count):
        t = i / SAMPLE_RATE
        value = 0.0
        for frequency, amplitude, decay, phase in partials:
            value += amplitude * math.sin(2.0 * math.pi * frequency * t + phase) * math.exp(-t / decay)

        # Short filtered-noise transient for the hammer/metal contact.
        if t < 0.05:
            white = rng.uniform(-1.0, 1.0)
            high_passed = white - 0.85 * previous_noise
            previous_noise = white
            value += 0.14 * high_passed * math.exp(-t / 0.006)

        samples.append(value)

    # 1.5 ms attack prevents a click at the start.
    attack = max(1, int(0.0015 * SAMPLE_RATE))
    for i in range(attack):
        samples[i] *= i / attack
    _fade(samples, 0.0, 0.12)
    return _normalize(samples, peak=0.88)


def _encode(source: Path, target: Path, *codec_args: str) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            "ffmpeg",
            "-y",
            "-v",
            "error",
            "-i",
            str(source),
            "-map_metadata",
            "-1",
            *codec_args,
            str(target),
        ],
        check=True,
    )


def main() -> None:
    if shutil.which("ffmpeg") is None:
        raise SystemExit("ffmpeg is required to encode the sound assets")

    bell = make_bell()
    silence = [0.0] * SAMPLE_RATE  # one second of PCM silence for the iOS audio keeper

    with tempfile.TemporaryDirectory() as temp_dir:
        temp = Path(temp_dir)
        bell_wav = temp / "bell.wav"
        silence_wav = temp / "silence.wav"
        _write_wave(bell_wav, bell)
        _write_wave(silence_wav, silence)

        _encode(bell_wav, OUTPUT_DIR / "bell.ogg", "-c:a", "libvorbis", "-q:a", "5")
        _encode(bell_wav, IOS_OUTPUT_DIR / "bell.m4a", "-c:a", "aac", "-b:a", "128k")
        _encode(silence_wav, IOS_OUTPUT_DIR / "silence.m4a", "-c:a", "aac", "-b:a", "32k")

    print(f"Wrote {OUTPUT_DIR / 'bell.ogg'} ({len(bell) / SAMPLE_RATE:.2f}s)")
    print(f"Wrote {IOS_OUTPUT_DIR / 'bell.m4a'} ({len(bell) / SAMPLE_RATE:.2f}s)")
    print(f"Wrote {IOS_OUTPUT_DIR / 'silence.m4a'} ({len(silence) / SAMPLE_RATE:.2f}s)")
    print("Left clapper assets in place (selected recorded wood strike)")


if __name__ == "__main__":
    main()

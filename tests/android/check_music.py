"""Usage: python check_music.py original.mp4 export.mp4 music.wav
Requires FFmpeg, ffprobe, scipy and numpy. One continuous music layer from t=0.
"""
import json
import subprocess
import sys

import numpy as np
from scipy.signal import correlate


def inspect(path):
    raw = subprocess.check_output([
        "ffprobe", "-v", "error", "-show_entries",
        "stream=codec_name,width,height,duration,start_time,r_frame_rate,sample_rate:frame=best_effort_timestamp_time,media_type",
        "-of", "json", path])
    info = json.loads(raw)
    video = next(s for s in info["streams"] if "width" in s)
    pts = np.array([float(f["best_effort_timestamp_time"]) for f in info["frames"]
                    if f["media_type"] == "video"])
    return video, pts, info["streams"]


def wave(path):
    return np.frombuffer(subprocess.check_output([
        "ffmpeg", "-loglevel", "error", "-i", path, "-vn", "-ac", "1",
        "-ar", "48000", "-f", "f32le", "-"]), np.float32)


def report(original, output, music):
    src, a, _ = inspect(original)
    dst, b, streams = inspect(output)
    audio = next(s for s in streams if s["codec_name"] == "aac")
    if len(a) != len(b) or not len(a) or any(src[k] != dst[k] for k in ("width", "height")):
        raise ValueError("Frame count or dimensions differ")
    error = round(1e6 * np.abs((a - a[0]) - (b - b[0])).max())
    print(dst, audio)
    print("Frames", len(a), len(b), "max PTS difference (us)", error)
    if dst["r_frame_rate"] != "30/1" or error > 25 or np.min(np.diff(b)) <= 0:
        raise ValueError("Frame timestamps differ")
    ref, mix = wave(music), wave(output)
    print("Time (s), lag (+ late, ms), normalized correlation")
    for t in [.7, 4, 8, 12, 15, 20, 30, 40, 50, 57.6, 60, 70, 79]:
        c = round(t * 48000)
        if c + 28800 > min(len(ref), len(mix)):
            continue
        r, m = ref[c-19200:c+19200], mix[c-28800:c+28800]
        score = correlate(m, r, "valid", method="fft")
        # Normalize each candidate separately. Louder adjacent passages
        # can otherwise dominate the peak around a fade.
        energy = np.r_[0., np.cumsum(m.astype(np.float64)**2)]
        denom = np.linalg.norm(r) * np.sqrt(energy[len(r):] - energy[:-len(r)])
        corr = np.divide(score, denom, out=np.zeros_like(score), where=denom > 1.e-8)
        j = np.argmax(corr)
        coef = float(corr[j])
        lag = (j - 9600) / 48 + 1000 * (float(audio["start_time"]) - b[0])
        print(t, round(lag, 3), round(coef, 4))
        if coef < .85 or abs(lag) > 1:
            raise ValueError("Low confidence or lag above 1 ms at " + str(t))


if __name__ == "__main__":
    report(*sys.argv[1:])

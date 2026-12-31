"""Compare all presentation timestamps after decoding the source and APK export."""
import json
import subprocess
import sys

def probe(path):
    command = ["ffprobe", "-v", "error", "-select_streams", "v:0",
               "-show_entries", "stream=codec_name,width,height,r_frame_rate:frame=best_effort_timestamp_time",
               "-of", "json", path]
    data = json.loads(subprocess.check_output(command))
    frames = [round(float(frame["best_effort_timestamp_time"]) * 1_000_000)
              for frame in data["frames"]]
    return data["streams"][0], [t - frames[0] for t in frames]

def verify(source, output):
    original, expected = probe(source)
    exported, actual = probe(output)
    print(original, len(expected), exported, len(actual))
    if not expected or len(actual) != len(expected):
        raise ValueError("missing or extra frames")
    if any(a >= b for a, b in zip(actual, actual[1:])):
        raise ValueError("non-monotonic timestamps")
    error = max(abs(a - b) for a, b in zip(expected, actual))
    print("max PTS difference (us)", error)
    if error > 25 or exported["codec_name"] != "h264":
        raise ValueError("unexpected timestamps or codec")

if __name__ == "__main__":
    verify(*sys.argv[1:])

"""Convert a tracked bilateral curl into a seam-aligned elbow angle curve."""
import argparse
import json
from pathlib import Path

import numpy as np
from scipy.ndimage import gaussian_filter1d, median_filter


def angles(frames, shoulder):
    flex = []
    for frame in frames:
        landmarks = frame["joints"]
        arm = [landmarks.get(str(index)) for index in (shoulder, shoulder + 2, shoulder + 4)]
        if any(joint is None or joint[3] < 0.7 for joint in arm):
            flex.append(np.nan)
            continue
        shoulder_point, elbow, wrist = np.array(arm)[:, :3]
        upper, lower = elbow - shoulder_point, wrist - elbow
        cosine = np.dot(upper, lower) / (np.linalg.norm(upper) * np.linalg.norm(lower))
        flex.append(np.degrees(np.arccos(np.clip(cosine, -1.0, 1.0))))
    return np.array(flex)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("capture", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--start", type=float, required=True)
    parser.add_argument("--end", type=float, required=True)
    args = parser.parse_args()
    capture = json.loads(args.capture.read_text())
    frames = [f for f in capture["frames"] if args.start <= f["time"] <= args.end]
    if len(frames) < 24:
        parser.error("Select a complete repetition.")
    times = np.array([f["time"] for f in frames])
    fps = 24
    sample_times = np.linspace(times[0], times[-1], round((times[-1] - times[0]) * fps) + 1)
    data = {"video_sha256": capture["video_sha256"], "model_sha256": capture["model_sha256"],
            "crop": capture["crop"], "source_seconds": [float(times[0]), float(times[-1])], "fps": fps}
    for side, shoulder in (("L", 11), ("R", 12)):
        flex = angles(frames, shoulder)
        valid = np.isfinite(flex)
        if valid.mean() < 0.9 or np.diff(times[valid]).max() > 0.25:
            raise ValueError(f"{side}: Too many untracked frames")
        filled = np.interp(times, times[valid], flex[valid])
        clean = gaussian_filter1d(median_filter(filled, size=5), sigma=1.5)
        resampled = np.interp(sample_times, times, clean)
        if max(resampled) - min(resampled) < 75 or max(resampled[0], resampled[-1]) > 25:
            raise ValueError(f"{side}: Expected an entire curl from the bottom position")
        # Close only the two short low-angle holds. Keep the captured rise and return.
        seam = min(round(fps * 0.25), len(resampled) // 5)
        baseline = (resampled[0] + resampled[-1]) / 2
        fade = np.linspace(0, 1, seam)
        resampled[:seam] = baseline + (resampled[:seam] - baseline) * fade
        resampled[-seam:] = baseline + (resampled[-seam:] - baseline) * fade[::-1]
        data[side] = {
            "valid_input_frames": int(valid.sum()), "input_frames": len(valid),
            "degrees": [round(float(value), 3) for value in resampled[:-1]],
        }
    args.output.write_text(json.dumps(data, indent=2) + "\n")


if __name__ == "__main__":
    main()

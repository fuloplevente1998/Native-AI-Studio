"""Generate one shared roller-angle curve from the filmed seated leg curl."""
import argparse
import json
from pathlib import Path

import numpy as np
from scipy.ndimage import gaussian_filter1d, median_filter

from joint_angles import angles


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("capture", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--start", type=float, required=True)
    parser.add_argument("--end", type=float, required=True)
    args = parser.parse_args()
    capture = json.loads(args.capture.read_text())
    frames = [frame for frame in capture["frames"] if args.start <= frame["time"] <= args.end]
    if len(frames) < 40:
        parser.error("Select a complete repetition.")
    times = np.array([frame["time"] for frame in frames])
    measured = np.array([angles(frames, joint) for joint in (23, 24)])
    tracked = np.isfinite(measured)
    valid = tracked.any(axis=0)
    if not valid.all():
        raise ValueError("Both knees are obscured in part of the selected repetition")
    # One rigid roller couples both knees. Average samples when both knees are
    # visible and use the visible knee alone when the far one is obscured.
    shared = np.nansum(measured, axis=0) / tracked.sum(axis=0)
    shared = median_filter(shared, size=7)
    shared = gaussian_filter1d(shared, sigma=capture["fps"] * 0.06)
    fps = 24
    sample_times = np.linspace(times[0], times[-1], round((times[-1] - times[0]) * fps) + 1)
    curve = np.interp(sample_times, times, shared)
    if min(curve[0], curve[-1]) > 25 or max(curve[0], curve[-1]) > 32 or np.ptp(curve) < 60:
        raise ValueError("Selected frames do not contain a full extension-to-flexion cycle")
    # Match the two extension endpoints for a loop, keeping the captured peak
    # and rate of movement outside the short seam crossfade.
    edge = round(fps * 0.28)
    baseline = (curve[0] + curve[-1]) / 2
    fade = 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, edge))
    curve[:edge] = baseline + (curve[:edge] - baseline) * fade
    curve[-edge:] = baseline + (curve[-edge:] - baseline) * fade[::-1]
    args.output.write_text(json.dumps({
        "video_sha256": capture["video_sha256"],
        "model_sha256": capture["model_sha256"],
        "source_seconds": [float(times[0]), float(times[-1])],
        "crop": capture["crop"],
        "fps": fps,
        "source_fps": capture["fps"],
        "source_frames": len(frames),
        "valid_knees": {"L": int(tracked[0].sum()), "R": int(tracked[1].sum()), "both": int(tracked.all(axis=0).sum())},
        "degrees": [round(float(value), 3) for value in curve[:-1]],
    }, indent=2) + "\n")


if __name__ == "__main__":
    main()

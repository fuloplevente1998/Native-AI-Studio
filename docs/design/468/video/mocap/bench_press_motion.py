"""Measure the height and timing of a barbell press in a fixed-angle video."""
import argparse
import hashlib
import json
from pathlib import Path

import cv2
import numpy as np
from scipy.ndimage import gaussian_filter1d


def gray_frame(video, frame):
    video.set(cv2.CAP_PROP_POS_FRAMES, frame)
    success, image = video.read()
    if not success:
        raise ValueError(f"Unable to decode video frame {frame}")
    return cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)


def track_hubs(video, reference, centers, start, stop):
    # The handle passing through each black plate makes a distinctive template.
    half = 20
    height, width = reference.shape
    templates = [reference[y - half:y + half, x - half:x + half] for x, y in centers]
    regions = [(x - 85, 0, x + 85, min(height, y + 280)) for x, y in centers]
    if any(x0 < 0 or x1 > width for x0, _, x1, _ in regions):
        raise ValueError("Selected hubs are too close to an edge for tracking")
    video.set(cv2.CAP_PROP_POS_FRAMES, start)
    matches = []
    for frame in range(start, stop):
        success, image = video.read()
        if not success:
            raise ValueError(f"Unable to decode video frame {frame}")
        gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
        points = []
        for template, (x0, y0, x1, y1) in zip(templates, regions, strict=True):
            scores = cv2.matchTemplate(gray[y0:y1, x0:x1], template, cv2.TM_CCOEFF_NORMED)
            _, score, _, (x, y) = cv2.minMaxLoc(scores)
            points.append([x + x0 + half, y + y0 + half, score])
        matches.append(points)
    return np.array(matches)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("video", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--start", type=float, required=True)
    parser.add_argument("--end", type=float, required=True)
    parser.add_argument("--reference", type=float, default=1.4)
    parser.add_argument("--centers", type=int, nargs=4, default=(410, 95, 894, 95))
    args = parser.parse_args()
    video = cv2.VideoCapture(str(args.video))
    if not video.isOpened():
        raise ValueError(f"Unable to open {args.video}")
    fps = video.get(cv2.CAP_PROP_FPS)
    start, stop = round(args.start * fps), round(args.end * fps)
    if start < 0 or stop - start < 50:
        parser.error("Select a complete press and return.")
    template = gray_frame(video, round(args.reference * fps))
    centers = (tuple(args.centers[:2]), tuple(args.centers[2:]))
    tracks = track_hubs(video, template, centers, start, stop)
    video.release()
    timestamps = np.arange(start, stop) / fps
    height = -tracks[:, :, 1].mean(axis=1)
    smoothed = gaussian_filter1d(height, sigma=fps * 0.055)
    travel = np.ptp(smoothed)
    max_jump = np.abs(np.diff(tracks[:, :, :2], axis=0)).max()
    correlation = np.corrcoef(tracks[:, 0, 1], tracks[:, 1, 1])[0, 1]
    if tracks[:, :, 2].min() < 0.45 or correlation < 0.96 or max_jump > 28 or travel < 70:
        raise ValueError("Plate tracking failed the agreement, confidence or continuity check")
    if min(smoothed[0], smoothed[-1]) < smoothed.max() - 0.12 * travel:
        raise ValueError("Select a full repetition starting and ending at extension")
    normalized = (smoothed - smoothed.min()) / travel
    out_fps = 24
    sample_times = np.linspace(timestamps[0], timestamps[-1], round((timestamps[-1] - timestamps[0]) * out_fps) + 1)
    curve = np.interp(sample_times, timestamps, normalized)
    edge = round(out_fps * 0.24)
    seam = (curve[0] + curve[-1]) / 2
    fade = 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, edge))
    curve[:edge] = seam + (curve[:edge] - seam) * fade
    curve[-edge:] = seam + (curve[-edge:] - seam) * fade[::-1]
    args.output.write_text(json.dumps({
        "video_sha256": hashlib.sha256(args.video.read_bytes()).hexdigest(),
        "source_seconds": [round(float(timestamps[0]), 6), round(float(timestamps[-1]), 6)],
        "source_fps": fps,
        "source_frames": len(tracks),
        "reference_seconds": args.reference,
        "plate_template_centers": centers,
        "minimum_match_score": round(float(tracks[:, :, 2].min()), 6),
        "plate_vertical_correlation": round(float(correlation), 6),
        "largest_frame_step_px": int(max_jump),
        "vertical_travel_px": round(float(travel), 3),
        "fps": out_fps,
        "height": [round(float(point), 6) for point in curve[:-1]],
    }, indent=2) + "\n")


if __name__ == "__main__":
    main()

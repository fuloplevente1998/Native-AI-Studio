"""Extract timestamped MediaPipe body landmarks from a local video file."""
import argparse
import hashlib
import json
from pathlib import Path

import cv2
import mediapipe as mp


def checksum(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("video", type=Path)
    parser.add_argument("model", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--start", type=float, required=True)
    parser.add_argument("--end", type=float, required=True)
    parser.add_argument("--crop", type=float, nargs=4, default=(0, 0, 1, 1), metavar=("X0", "Y0", "X1", "Y1"))
    args = parser.parse_args()
    x0, y0, x1, y1 = args.crop
    if not (0 <= x0 < x1 <= 1 and 0 <= y0 < y1 <= 1 and 0 <= args.start < args.end):
        parser.error("Expected normalized crop and positive clip interval.")

    detector = mp.tasks.vision.PoseLandmarker
    options = mp.tasks.vision.PoseLandmarkerOptions(
        base_options=mp.tasks.BaseOptions(model_asset_path=str(args.model)),
        running_mode=mp.tasks.vision.RunningMode.VIDEO,
    )
    video = cv2.VideoCapture(str(args.video))
    if not video.isOpened():
        raise ValueError(f"Unable to open {args.video}")
    fps = video.get(cv2.CAP_PROP_FPS)
    start, stop = round(args.start * fps), round(args.end * fps)
    video.set(cv2.CAP_PROP_POS_FRAMES, start)
    # Body landmarks only. Exclude the facial landmarks at indices 0 through 10.
    joints = range(11, 33)
    frames = []
    with detector.create_from_options(options) as model:
        for index in range(start, stop):
            success, frame = video.read()
            if not success:
                raise ValueError(f"Could not decode frame {index}")
            height, width = frame.shape[:2]
            crop = frame[round(height * y0):round(height * y1), round(width * x0):round(width * x1)]
            rgb = cv2.cvtColor(crop, cv2.COLOR_BGR2RGB)
            result = model.detect_for_video(mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb), round(index * 1000 / fps))
            pose = {}
            if result.pose_world_landmarks:
                for joint in joints:
                    landmark = result.pose_world_landmarks[0][joint]
                    pose[joint] = [round(getattr(landmark, axis), 5) for axis in ("x", "y", "z", "visibility")]
            frames.append({"time": round(index / fps, 6), "joints": pose})
    video.release()
    args.output.write_text(json.dumps({
        "video_sha256": checksum(args.video),
        "model_sha256": checksum(args.model),
        "fps": fps,
        "crop": args.crop,
        "frames": frames,
    }, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    main()

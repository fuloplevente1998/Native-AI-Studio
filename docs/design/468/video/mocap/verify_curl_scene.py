"""Measure the rendered rig's elbow flexion, dumbbell alignment and framing."""
import json
import math
from pathlib import Path
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector


def main():
    motion_path, report = (Path(arg) for arg in sys.argv[sys.argv.index("--") + 1:])
    motion = json.loads(motion_path.read_text())
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    body = bpy.data.objects["TP_Body"]
    low_x, low_y, high_x, high_y = 1.0, 1.0, 0.0, 0.0
    side_stats = {}
    for side in ("L", "R"):
        side_stats[side] = {"elbow_error_max_deg": 0.0, "grip_offset_error_max_mm": 0.0,
                            "first_to_last_grip_mm": 0.0, "elbow_range_deg": [180.0, 0.0]}
    seam_start = {}
    for frame in range(scene.frame_start, scene.frame_end + 1):
        scene.frame_set(frame)
        depsgraph = bpy.context.evaluated_depsgraph_get()
        visible = [body.evaluated_get(depsgraph)]
        for side in ("L", "R"):
            upper = arm.pose.bones[f"upperarm01.{side}"]
            lower = arm.pose.bones[f"lowerarm01.{side}"]
            wrist = arm.pose.bones[f"wrist.{side}"]
            upper_dir = lower.head - upper.head
            lower_dir = wrist.head - lower.head
            elbow_angle = math.degrees(upper_dir.angle(lower_dir))
            dumbbell = bpy.data.objects[f"Dumbbell.{side}"]
            visible.extend(child.evaluated_get(depsgraph) for child in dumbbell.children)
            center = dumbbell.matrix_world.translation
            axis = dumbbell.matrix_world.to_3x3() @ Vector((1, 0, 0))
            along_handle = (center - wrist.head).dot(axis.normalized())
            wrist_distance = (center - wrist.head).length
            stats = side_stats[side]
            stats["elbow_error_max_deg"] = max(stats["elbow_error_max_deg"],
                                                 abs(elbow_angle - motion[side]["degrees"][frame - 1]))
            offset = abs(wrist_distance - math.hypot(0.085, 0.020))
            stats["grip_offset_error_max_mm"] = max(stats["grip_offset_error_max_mm"],
                                                       1000 * math.hypot(offset, along_handle))
            stats["elbow_range_deg"][0] = min(stats["elbow_range_deg"][0], elbow_angle)
            stats["elbow_range_deg"][1] = max(stats["elbow_range_deg"][1], elbow_angle)
            if frame == scene.frame_start:
                seam_start[side] = center.copy()
            if frame == scene.frame_end:
                stats["first_to_last_grip_mm"] = (center - seam_start[side]).length * 1000

        for obj in visible:
            for corner in obj.bound_box:
                uv = world_to_camera_view(scene, scene.camera, obj.matrix_world @ Vector(corner))
                low_x, high_x = min(low_x, uv.x), max(high_x, uv.x)
                low_y, high_y = min(low_y, uv.y), max(high_y, uv.y)

    if scene.frame_end != len(motion["L"]["degrees"]) or motion["video_sha256"] != scene["motion_source_sha256"]:
        raise ValueError("Source or frame count mismatch")
    if min(low_x, low_y) < 0 or max(high_x, high_y) > 1:
        raise ValueError("Body or equipment extends outside the complete frame")
    for side, stats in side_stats.items():
        if stats["elbow_error_max_deg"] > 4 or stats["grip_offset_error_max_mm"] > 2:
            raise ValueError(f"{side}: Incorrect elbow retarget or dumbbell placement {stats}")
        if stats["first_to_last_grip_mm"] > 3:
            raise ValueError(f"{side}: The loop seam moves the grip by more than 3 mm {stats}")
    report.write_text(json.dumps({
        "frames": scene.frame_end,
        "fps": scene.render.fps,
        "normalized_screen_bounds": [round(x, 6) for x in (low_x, low_y, high_x, high_y)],
        "sides": side_stats,
    }, indent=2) + "\n")


if __name__ == "__main__":
    main()

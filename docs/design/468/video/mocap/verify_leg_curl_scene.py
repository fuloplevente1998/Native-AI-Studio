"""Measure knee flexion, fixed-axis motion, calf contact and framing per frame."""
import json
import math
from pathlib import Path
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector


def mesh_hit(body, start, direction, distance):
    inverse = body.matrix_world.inverted()
    hit, point, _, _ = body.ray_cast(inverse @ start, (inverse.to_3x3() @ direction).normalized(), distance=distance)
    if not hit:
        raise ValueError(f"No contact surface in ray from {tuple(start)}")
    return body.matrix_world @ point


def main():
    motion_path, report = (Path(arg) for arg in sys.argv[sys.argv.index("--") + 1:])
    motion = json.loads(motion_path.read_text())
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    hinge = bpy.data.objects["Roller pivot"]
    roller = bpy.data.objects["Calf roller"]
    restraint = bpy.data.objects["Thigh restraint"]
    torso = bpy.data.objects["TP_Body"]
    if scene.frame_end != len(motion["degrees"]) or motion["video_sha256"] != scene["motion_source_sha256"]:
        raise ValueError("Source or frame count mismatch")
    scene.frame_set(scene.frame_start)
    hinge_start = hinge.matrix_world.translation.copy()
    roller_start = roller.matrix_world.translation.copy()
    min_x, min_y, max_x, max_y = 1.0, 1.0, 0.0, 0.0
    bounds = {"knee_flexion_error_max_deg": 0.0, "knee_axis_error_max_mm": 0.0, "pivot_drift_max_mm": 0.0,
              "roller_radius_error_max_mm": 0.0, "calf_gap_interval_mm": [math.inf, -math.inf],
              "thigh_gap_interval_mm": [math.inf, -math.inf]}

    for frame, expected in enumerate(motion["degrees"], start=1):
        scene.frame_set(frame)
        depsgraph = bpy.context.evaluated_depsgraph_get()
        body = torso.evaluated_get(depsgraph)
        center = roller.matrix_world.translation
        pivot = hinge.matrix_world.translation
        rest = restraint.matrix_world.translation
        bounds["pivot_drift_max_mm"] = max(bounds["pivot_drift_max_mm"], (pivot - hinge_start).length * 1000)
        bounds["roller_radius_error_max_mm"] = max(
            bounds["roller_radius_error_max_mm"], abs((center - pivot).length - scene["roller_radius"]) * 1000
        )
        for side in "LR":
            hip, knee, ankle = [arm.matrix_world @ arm.pose.bones[f"{name}.{side}"].head
                                for name in ("upperleg01", "lowerleg01", "foot")]
            shin = (ankle - knee).normalized()
            measured = math.degrees((knee - hip).angle(shin))
            bounds["knee_flexion_error_max_deg"] = max(bounds["knee_flexion_error_max_deg"], abs(measured - expected))
            knee_offset = math.hypot(knee.y - pivot.y, knee.z - pivot.z) * 1000
            bounds["knee_axis_error_max_mm"] = max(bounds["knee_axis_error_max_mm"], knee_offset)

            on_roller = Vector((knee.x, center.y, center.z))
            shin_point = knee + (on_roller - knee).dot(shin) * shin
            surface = mesh_hit(body, on_roller, (shin_point - on_roller).normalized(), 0.16)
            calf_gap = ((surface - on_roller).length - scene["roller_pad_radius"]) * 1000
            above_thigh = Vector((knee.x, rest.y, rest.z + 0.2))
            thigh = mesh_hit(body, above_thigh, Vector((0, 0, -1)), 0.5)
            thigh_gap = (rest.z - 0.053 - thigh.z) * 1000
            for key, gap in (("calf_gap_interval_mm", calf_gap), ("thigh_gap_interval_mm", thigh_gap)):
                lo, hi = bounds[key]
                bounds[key] = [min(lo, gap), max(hi, gap)]

        for obj in scene.objects:
            if obj.type != "MESH" or obj.name == "Stúdiópadló":
                continue
            evaluated = obj.evaluated_get(depsgraph)
            for corner in evaluated.bound_box:
                uv = world_to_camera_view(scene, scene.camera, evaluated.matrix_world @ Vector(corner))
                min_x, min_y = min(min_x, uv.x), min(min_y, uv.y)
                max_x, max_y = max(max_x, uv.x), max(max_y, uv.y)

    bounds["roller_seam_mm"] = (roller.matrix_world.translation - roller_start).length * 1000
    if not (
        0 <= min(min_x, min_y) and max(max_x, max_y) <= 1
        and bounds["knee_flexion_error_max_deg"] < 3.0
        and max(bounds["pivot_drift_max_mm"], bounds["roller_radius_error_max_mm"], bounds["knee_axis_error_max_mm"]) < 1.0
        and bounds["roller_seam_mm"] < 3.0
        and all(-2.0 <= lo <= hi <= 3.0 for lo, hi in (bounds["calf_gap_interval_mm"], bounds["thigh_gap_interval_mm"]))
    ):
        raise ValueError(f"Geometry or framing verification failed: {bounds}, {(min_x, min_y, max_x, max_y)}")
    report.write_text(json.dumps({
        "frames": scene.frame_end,
        "fps": scene.render.fps,
        "normalized_screen_bounds": [round(x, 6) for x in (min_x, min_y, max_x, max_y)],
        **bounds,
    }, indent=2) + "\n")


if __name__ == "__main__":
    main()

"""Measure bar tracking, body supports, grip and framing in the hand-keyed close-grip bench press."""
import json
from pathlib import Path
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_close_grip import surface_z
from poses import CLOSE_GRIP, sample


def main():
    report = Path(sys.argv[sys.argv.index("--") + 1])
    heights = sample(CLOSE_GRIP)
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    torso = bpy.data.objects["TP_Body"]
    bar = bpy.data.objects["Shared bar"]
    if scene.frame_end != len(heights) or scene["exercise_id"] != "close-grip-bench":
        raise ValueError("Exercise or frame count mismatch")
    low_z, high_z = scene["vertical_range"]
    low_y, high_y = scene["fore_aft_range"]
    min_x, min_y, max_x, max_y = 1.0, 1.0, 0.0, 0.0
    bounds = {"bar_path_error_max_mm": 0.0, "grip_error_max_mm": 0.0, "floor_error_max_mm": 0.0,
              "pad_support_gap_max_mm": 0.0, "chest_clearance_min_mm": float("inf"),
              "safety_clearance_min_mm": float("inf")}
    first = None
    safety_arms = [obj for obj in scene.objects if obj.name.startswith("Safety arm")]
    for frame, height in enumerate(heights, start=1):
        scene.frame_set(frame)
        depsgraph = bpy.context.evaluated_depsgraph_get()
        body = torso.evaluated_get(depsgraph)
        position = bar.matrix_world.translation.copy()
        if first is None:
            first = position
        expected = Vector((0, low_y + height * (high_y - low_y), low_z + height * (high_z - low_z)))
        bounds["bar_path_error_max_mm"] = max(bounds["bar_path_error_max_mm"], (position - expected).length * 1000)
        if abs((bar.matrix_world.to_3x3() @ Vector((1, 0, 0))).normalized().x - 1) > 1e-6:
            raise ValueError(f"Tilted bar at frame {frame}")

        chest = surface_z(body, 0, position.y, 1.10, -1)
        bar_bottom = position.z - scene["bar_radius"]
        bounds["chest_clearance_min_mm"] = min(bounds["chest_clearance_min_mm"], 1000 * (bar_bottom - chest))
        for obj in safety_arms:
            if abs(position.y - obj.location.y) <= obj.dimensions.y / 2:
                gap = bar_bottom - obj.location.z - obj.dimensions.z / 2
                bounds["safety_clearance_min_mm"] = min(bounds["safety_clearance_min_mm"], 1000 * gap)
        for y in (0.30, -0.14):
            contact = surface_z(body, 0, y, 0.20, 1)
            bounds["pad_support_gap_max_mm"] = max(bounds["pad_support_gap_max_mm"],
                                                      abs(contact - scene["pad_top"]) * 1000)

        mesh = body.to_mesh()
        try:
            points = [body.matrix_world @ vertex.co for vertex in mesh.vertices]
            for side, sign in (("L", 1), ("R", -1)):
                wrist = arm.matrix_world @ arm.pose.bones[f"wrist.{side}"].head
                foot = arm.matrix_world @ arm.pose.bones[f"foot.{side}"].head
                expected_grip = position + Vector((sign * scene["grip_half"], 0, 0))
                grip = wrist + Vector(scene[f"grip_offset_{side}"])
                floor = min(point.z for point in points if point.y < foot.y + 0.11 and point.x * sign > 0.14)
                bounds["grip_error_max_mm"] = max(bounds["grip_error_max_mm"], (grip - expected_grip).length * 1000)
                bounds["floor_error_max_mm"] = max(bounds["floor_error_max_mm"], abs(floor) * 1000)
        finally:
            body.to_mesh_clear()

        for obj in scene.objects:
            if obj.type != "MESH" or obj.name == "Stúdiópadló":
                continue
            evaluated = obj.evaluated_get(depsgraph)
            for corner in evaluated.bound_box:
                uv = world_to_camera_view(scene, scene.camera, evaluated.matrix_world @ Vector(corner))
                min_x, max_x = min(min_x, uv.x), max(max_x, uv.x)
                min_y, max_y = min(min_y, uv.y), max(max_y, uv.y)

    bounds["bar_seam_mm"] = (position - first).length * 1000
    if not (
        0 <= min(min_x, min_y) and max(max_x, max_y) <= 1
        and max(bounds["bar_path_error_max_mm"], bounds["grip_error_max_mm"], bounds["floor_error_max_mm"]) < 1
        and bounds["pad_support_gap_max_mm"] < 6
        and 0 <= bounds["chest_clearance_min_mm"] < 12
        and 0 < bounds["safety_clearance_min_mm"] < float("inf")
        and bounds["bar_seam_mm"] < 3
    ):
        raise ValueError(f"Geometry or framing verification failed: {bounds}, {(min_x, min_y, max_x, max_y)}")
    report.write_text(json.dumps({
        "frames": scene.frame_end,
        "fps": scene.render.fps,
        "normalized_screen_bounds": [round(x, 6) for x in (min_x, min_y, max_x, max_y)],
        "grip_width_mm": scene["grip_half"] * 2000,
        "bar_vertical_travel_mm": (high_z - low_z) * 1000,
        **bounds,
    }, indent=2) + "\n")


if __name__ == "__main__":
    main()

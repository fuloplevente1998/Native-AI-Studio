"""Build and validate an original barbell curl using hand-placed flexion poses."""
import json
import math
from pathlib import Path
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pilot_scene import basis, cylinder, load_studio, material, point_bone
from poses import BARBELL_CURL, FPS, sample


def main():
    studio, output, report = (Path(arg) for arg in sys.argv[sys.argv.index("--") + 1:])
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    pose, rest = arm.pose.bones, arm.data.bones
    body = bpy.data.objects["TP_Body"]
    arm.animation_data_clear()
    load_studio(scene, studio)

    camera = bpy.data.objects.new("Curl Camera", bpy.data.cameras.new("Curl Camera"))
    scene.collection.objects.link(camera)
    camera.location = (1.45, -4.6, 1.18)
    camera.rotation_euler = (Vector((0, -0.07, 0.92)) - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 2.85
    scene.camera = camera

    steel = material("Bar steel", (0.32, 0.34, 0.37), 0.84)
    rubber = material("Plates", (0.034, 0.038, 0.042))
    bar = bpy.data.objects.new("Shared curl bar", None)
    scene.collection.objects.link(bar)
    cylinder("Shaft", (-0.79, 0, 0), (0.79, 0, 0), 0.014, steel, bar)
    for sign in (-1, 1):
        for name, a, b, radius, mat in (
            ("Sleeve", 0.50, 0.79, 0.022, steel),
            ("Plate", 0.54, 0.595, 0.125, rubber),
            ("Collar", 0.595, 0.625, 0.036, steel),
        ):
            cylinder(name, (sign * a, 0, 0), (sign * b, 0, 0), radius, mat, bar)

    arms = {}
    upper_lateral, upper_forward = 0.12, 0.15
    sagittal_reach = math.hypot(1, upper_forward)
    sagittal_tilt = math.atan(upper_forward)
    projection = sagittal_reach / math.hypot(sagittal_reach, upper_lateral)
    for side, sign in (("L", 1), ("R", -1)):
        upper, lower, wrist = (pose[f"{bone}.{side}"] for bone in ("upperarm01", "lowerarm01", "wrist"))
        for bone in (upper, lower, wrist):
            bone.rotation_mode = "QUATERNION"
        direction = Vector((upper_lateral * sign, -upper_forward, -1)).normalized()
        point_bone(upper, direction, endpoint=lower)
        hand_rest = basis(rest[f"finger3-1.{side}"].head_local - wrist.bone.head_local,
                          rest[f"finger2-1.{side}"].head_local - rest[f"finger5-1.{side}"].head_local)
        arms[side] = (upper, lower, wrist, hand_rest)
        for finger in range(1, 6):
            for segment in range(1, 4):
                digit = pose[f"finger{finger}-{segment}.{side}"]
                digit.rotation_mode = "XYZ"
                curls = (32, 48, 34) if finger == 1 else (56, 70, 38)
                digit.rotation_euler.x = math.radians(curls[segment - 1])

    frames = sample(BARBELL_CURL)
    scene.frame_start, scene.frame_end = 1, len(frames)
    previous = {}
    max_grip_error, max_elbow_error = 0.0, 0.0
    for frame, flex in enumerate(frames, start=1):
        grips = []
        for side, sign in (("L", 1), ("R", -1)):
            upper, lower, wrist, hand_rest = arms[side]
            # Compensate for the fixed outward angle of the upper arm.
            angle = sagittal_tilt + math.acos(math.cos(math.radians(flex)) / projection)
            forearm = Vector((0, -math.sin(angle), -math.cos(angle)))
            point_bone(lower, forearm, endpoint=wrist)
            hand_basis = basis(forearm, Vector((sign, 0, 0)))
            orientation = (hand_basis @ hand_rest.inverted() @ wrist.bone.matrix_local.to_3x3()).to_4x4()
            orientation.translation = wrist.head
            wrist.matrix = orientation
            bpy.context.view_layer.update()
            grip = wrist.head + forearm * 0.083 + hand_basis.col[2] * sign * 0.021
            grips.append(grip)
            actual = math.degrees((lower.head - upper.head).angle(wrist.head - lower.head))
            max_elbow_error = max(max_elbow_error, abs(actual - flex))
            for bone in (upper, lower, wrist):
                rotation = bone.rotation_quaternion.copy()
                if bone.name in previous:
                    rotation.make_compatible(previous[bone.name])
                bone.rotation_quaternion = rotation
                previous[bone.name] = rotation
                bone.keyframe_insert("rotation_quaternion", frame=frame)

        delta = grips[0] - grips[1]
        max_grip_error = max(max_grip_error, math.hypot(delta.y, delta.z) * 500)
        bar.location = (grips[0] + grips[1]) / 2
        bar.keyframe_insert("location", frame=frame)
        if frame == 1:
            grip_width = delta.x * 1000
            start_bar = bar.location.copy()

    scene.render.engine = "CYCLES"
    scene.cycles.samples = 6
    scene.cycles.use_denoising = False
    scene.render.resolution_x = 512
    scene.render.resolution_y = 384
    scene.render.resolution_percentage = 100
    scene.render.fps = FPS
    scene.render.image_settings.file_format = "PNG"
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.exposure = -0.35

    max_width_drift = 0.0
    min_clearance_mm, minimum_frame = math.inf, None
    min_x, min_y, max_x, max_y = 1.0, 1.0, 0.0, 0.0
    for frame in range(1, len(frames) + 1):
        scene.frame_set(frame)
        depsgraph = bpy.context.evaluated_depsgraph_get()
        # Check the shaft against the front of the thighs and torso between the grips.
        evaluated_body = body.evaluated_get(depsgraph)
        inverse = evaluated_body.matrix_world.inverted()
        for x in (-0.12, -0.06, 0.0, 0.06, 0.12):
            for dz in (-0.010, 0.0, 0.010):
                front = Vector((x, bar.location.y - 0.5, bar.location.z + dz))
                hit, point, _, _ = evaluated_body.ray_cast(inverse @ front, inverse.to_3x3() @ Vector((0, 1, 0)), distance=0.9)
                if hit:
                    shaft_surface = bar.location.y + math.sqrt(0.014 ** 2 - dz ** 2)
                    gap = (evaluated_body.matrix_world @ point).y - shaft_surface
                    if gap * 1000 < min_clearance_mm:
                        min_clearance_mm, minimum_frame = gap * 1000, frame
        width = (pose["wrist.L"].head.x - pose["wrist.R"].head.x) * 1000
        max_width_drift = max(max_width_drift, abs(width - grip_width))
        for obj in [body, *bar.children]:
            evaluated = obj.evaluated_get(depsgraph)
            for corner in evaluated.bound_box:
                uv = world_to_camera_view(scene, scene.camera, evaluated.matrix_world @ Vector(corner))
                min_x, max_x = min(min_x, uv.x), max(max_x, uv.x)
                min_y, max_y = min(min_y, uv.y), max(max_y, uv.y)
    seam_error = (bar.location - start_bar).length * 1000
    if max(max_grip_error, max_width_drift, seam_error) > 1 or max_elbow_error > 2:
        raise ValueError(f"Grip, wrist span, seam or flexion check failed: {max_grip_error}, {max_width_drift}, {seam_error}, {max_elbow_error}")
    if not math.isfinite(min_clearance_mm) or min_clearance_mm < 0:
        raise ValueError(f"Shaft within body silhouette: {min_clearance_mm:.2f} mm at frame {minimum_frame}")
    if min(min_x, min_y) < 0 or max(max_x, max_y) > 1:
        raise ValueError("Body or equipment extends outside the complete frame")
    report.write_text(json.dumps({
        "frames": len(frames), "fps": FPS, "grip_width_mm": grip_width,
        "max_grip_alignment_error_mm": max_grip_error,
        "max_grip_width_drift_mm": max_width_drift,
        "max_elbow_flexion_error_deg": max_elbow_error,
        "bar_seam_error_mm": seam_error,
        "minimum_sampled_shaft_clearance_mm": min_clearance_mm,
        "normalized_screen_bounds": [round(x, 6) for x in (min_x, min_y, max_x, max_y)],
    }, indent=2) + "\n")

    scene["exercise_id"] = "barbell-curl"
    scene.frame_set(1)
    bpy.ops.wm.save_as_mainfile(filepath=str(output))


if __name__ == "__main__":
    main()

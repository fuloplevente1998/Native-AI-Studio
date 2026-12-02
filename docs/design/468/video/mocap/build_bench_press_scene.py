"""Use the filmed bar height to drive a shared bar and two constrained grips."""
import json
import math
from pathlib import Path
import sys

import bpy
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pilot_scene import basis, box, cylinder, load_studio, material, point_bone


def two_segment_joint(start, end, length1, length2, pole):
    axis = end - start
    distance = axis.length
    if not abs(length1 - length2) < distance < length1 + length2:
        raise ValueError(f"Unreachable target for limb: {distance:.3f} m")
    line = axis.normalized()
    perpendicular = (pole - line * pole.dot(line)).normalized()
    along = (length1 ** 2 - length2 ** 2 + distance ** 2) / (2 * distance)
    return start + line * along + perpendicular * math.sqrt(max(0, length1 ** 2 - along ** 2))


def surface_z(body, x, y, start_z, direction):
    inverse = body.matrix_world.inverted()
    hit, point, _, _ = body.ray_cast(inverse @ Vector((x, y, start_z)),
                                      inverse.to_3x3() @ Vector((0, 0, direction)), distance=0.65)
    if not hit:
        raise ValueError("Body surface not found")
    return (body.matrix_world @ point).z


def main():
    studio, motion, output = (Path(arg) for arg in sys.argv[sys.argv.index("--") + 1:])
    data = json.loads(motion.read_text())
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    pose, rest = arm.pose.bones, arm.data.bones
    arm.animation_data_clear()
    load_studio(scene, studio)
    arm.rotation_euler.x = -math.pi / 2
    arm.location = (0, -1.15, 0.62)
    bpy.context.view_layer.update()
    world = arm.matrix_world.copy()
    local = world.inverted()

    def move_limb(first, second, end, end_target, pole):
        start = world @ first.head
        length1 = (second.head - first.head).length
        length2 = (end.head - second.head).length
        joint = two_segment_joint(start, end_target, length1, length2, pole)
        point_bone(first, local.to_3x3() @ (joint - start), endpoint=second)
        point_bone(second, local.to_3x3() @ (end_target - joint), endpoint=end)

    for side, sign in (("L", 1), ("R", -1)):
        thigh, shin, foot = (pose[f"{bone}.{side}"] for bone in ("upperleg01", "lowerleg01", "foot"))
        ankle = Vector((0.275 * sign, -0.72, rest[f"foot.{side}"].head_local.z))
        move_limb(thigh, shin, foot, ankle, Vector((0.20 * sign, -1, 0.8)))
        orientation = foot.bone.matrix_local.copy()
        orientation.translation = ankle
        foot.matrix = local @ orientation
        bpy.context.view_layer.update()

    body = bpy.data.objects["TP_Body"].evaluated_get(bpy.context.evaluated_depsgraph_get())
    back_y, hip_y = 0.30, -0.14
    back_z = surface_z(body, 0.0, back_y, 0.20, 1)
    hip_z = surface_z(body, 0.0, hip_y, 0.20, 1)
    pad_top = min(back_z, hip_z)
    torso_y = (world @ pose["upperarm01.L"].head).y
    bar_bottom_y = torso_y - 0.155
    bar_top_y = torso_y - 0.02
    bar_radius = 0.014
    bar_bottom_z = surface_z(body, 0, bar_bottom_y, 1.10, -1) + bar_radius + 0.004
    hand_height = 0.082
    grip_half = 0.328

    stand = material("Rack frame", (0.10, 0.12, 0.14), 0.45)
    steel = material("Bar steel", (0.38, 0.41, 0.45), 0.85)
    pad = material("Bench padding", (0.023, 0.039, 0.051))
    plate = material("Weight plates", (0.026, 0.028, 0.033))
    bench_y = 0.088
    box("Bench pad", (0, bench_y, pad_top - 0.035), (0.32, 1.25, 0.07), pad, 0.022)
    box("Bench spine", (0, bench_y, pad_top - 0.092), (0.13, 1.05, 0.067), stand)
    for y in (-0.39, 0.53):
        box("Bench foot", (0, y, 0.055), (0.55, 0.13, 0.075), stand)
        box("Bench leg", (0, y, (pad_top - 0.06) / 2), (0.086, 0.09, pad_top - 0.13), stand)

    for x in (-0.525, 0.525):
        box("Rack floor rail", (x, 0.21, 0.059), (0.109, 1.26, 0.073), stand)
        box("Rack upright", (x, 0.64, 0.69), (0.075, 0.075, 1.31), stand)
        box("Rack cradle", (x, 0.555, 1.078), (0.065, 0.16, 0.045), steel)
        box("Safety arm", (x, 0.36, bar_bottom_z - 0.097), (0.070, 0.52, 0.044), stand)

    bar = bpy.data.objects.new("Shared bar", None)
    scene.collection.objects.link(bar)
    cylinder("Shaft", (-1.02, 0, 0), (1.02, 0, 0), bar_radius, steel, bar)
    for sign in (-1, 1):
        for name, a, b, radius, mat in (
            ("Sleeve", 0.62, 1.02, 0.022, steel),
            ("Plate", 0.67, 0.72, 0.175, plate),
            ("Collar", 0.73, 0.756, 0.039, steel),
        ):
            cylinder(name, (sign * a, 0, 0), (sign * b, 0, 0), radius, mat, bar)

    grip_long = Vector((0, 0, 1))
    wrists = {}
    top_limits = []
    for side, sign in (("L", 1), ("R", -1)):
        upper, lower, wrist = (pose[f"{bone}.{side}"] for bone in ("upperarm01", "lowerarm01", "wrist"))
        hand_basis = basis(grip_long, Vector((-sign, 0, 0)))
        wrist_to_center = grip_long * hand_height + hand_basis.col[2] * sign * 0.021
        grip_rotation = hand_basis @ basis(
            rest[f"finger3-1.{side}"].head_local - wrist.bone.head_local,
            rest[f"finger2-1.{side}"].head_local - rest[f"finger5-1.{side}"].head_local,
        ).inverted() @ wrist.bone.matrix_local.to_3x3()
        shoulder = world @ upper.head
        reach = (lower.head - upper.head).length + (wrist.head - lower.head).length - 0.015
        offset = Vector((sign * grip_half, bar_top_y, 0)) - wrist_to_center - shoulder
        top_limits.append(shoulder.z + hand_height + math.sqrt(reach ** 2 - offset.x ** 2 - offset.y ** 2))
        wrists[side] = (upper, lower, wrist, grip_rotation, wrist_to_center)
        for bone in (upper, lower, wrist):
            bone.rotation_mode = "QUATERNION"
        for finger in range(1, 6):
            for segment in range(1, 4):
                digit = pose[f"finger{finger}-{segment}.{side}"]
                digit.rotation_mode = "XYZ"
                curl = (32, 48, 34) if finger == 1 else (56, 70, 38)
                digit.rotation_euler.x = math.radians(curl[segment - 1])

    # The source provides the cycle's timing and normalized vertical travel.
    # Absolute height and fore-aft travel are constrained by this rig and bench.
    bar_top_z = min(top_limits)
    scene.frame_start = 1
    scene.frame_end = len(data["height"])
    previous = {}
    for frame, progress in enumerate(data["height"], start=1):
        bar.location = (0, bar_bottom_y + progress * (bar_top_y - bar_bottom_y),
                        bar_bottom_z + progress * (bar_top_z - bar_bottom_z))
        bar.keyframe_insert("location", frame=frame)
        for side, sign in (("L", 1), ("R", -1)):
            upper, lower, wrist, grip_rotation, wrist_to_center = wrists[side]
            grip = bar.location + Vector((sign * grip_half, 0, 0))
            target = grip - wrist_to_center
            move_limb(upper, lower, wrist, target, Vector((sign, -0.46, 0.02)))
            transform = grip_rotation.to_4x4()
            transform.translation = world @ wrist.head
            wrist.matrix = local @ transform
            bpy.context.view_layer.update()
            for bone in (upper, lower, wrist):
                rotation = bone.rotation_quaternion.copy()
                if bone.name in previous:
                    rotation.make_compatible(previous[bone.name])
                bone.rotation_quaternion = rotation
                previous[bone.name] = rotation
                bone.keyframe_insert("rotation_quaternion", frame=frame)

    camera = bpy.data.objects.new("Bench press camera", bpy.data.cameras.new("Bench press camera"))
    scene.collection.objects.link(camera)
    camera.location = (3.4, -4.4, 2.45)
    camera.rotation_euler = (Vector((0, 0.0, 0.58)) - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 3.14
    scene.camera = camera

    scene["exercise_id"] = "bench-press"
    scene["motion_source_sha256"] = data["video_sha256"]
    scene["bar_radius"] = bar_radius
    scene["grip_half"] = grip_half
    scene["fore_aft_range"] = [bar_bottom_y, bar_top_y]
    scene["vertical_range"] = [bar_bottom_z, bar_top_z]
    scene["pad_top"] = pad_top
    for side, (_, _, _, _, offset) in wrists.items():
        scene[f"grip_offset_{side}"] = offset
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 6
    scene.cycles.use_denoising = False
    scene.render.resolution_x = 512
    scene.render.resolution_y = 384
    scene.render.resolution_percentage = 100
    scene.render.fps = data["fps"]
    scene.render.image_settings.file_format = "PNG"
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.exposure = -0.35
    scene.frame_set(1)
    bpy.ops.wm.save_as_mainfile(filepath=str(output))


if __name__ == "__main__":
    main()

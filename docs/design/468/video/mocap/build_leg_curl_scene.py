"""Retarget the measured seated curl to the shared rig and a rigid machine."""
import json
import math
from pathlib import Path
import sys

import bpy
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pilot_scene import basis, load_studio, material, point_bone


def finish(obj, name, mat, radius):
    obj.name = name
    obj.data.materials.append(mat)
    bevel = obj.modifiers.new("Rounded edges", "BEVEL")
    bevel.width = radius
    bevel.segments = 3
    obj.modifiers.new("Face normals", "WEIGHTED_NORMAL")
    return obj


def box(name, center, size, mat, radius=0.012):
    bpy.ops.mesh.primitive_cube_add(size=1, location=center)
    obj = bpy.context.object
    obj.dimensions = size
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    return finish(obj, name, mat, radius)


def cylinder(name, start, end, size, mat, parent=None):
    start, end = Vector(start), Vector(end)
    axis = end - start
    bpy.ops.mesh.primitive_cylinder_add(vertices=40, radius=size, depth=axis.length)
    obj = bpy.context.object
    obj.parent = parent
    obj.location = (start + end) / 2
    obj.rotation_euler = axis.to_track_quat("Z", "Y").to_euler()
    return finish(obj, name, mat, 0.004)


def main():
    studio, motion, output = (Path(arg) for arg in sys.argv[sys.argv.index("--") + 1:])
    data = json.loads(motion.read_text())
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    pose, rest = arm.pose.bones, arm.data.bones
    arm.animation_data_clear()
    load_studio(scene, studio)

    metal = material("Machine frame", (0.095, 0.115, 0.132), 0.45)
    pivot_mat = material("Pivot and guides", (0.29, 0.33, 0.36), 0.64)
    pad = material("Upholstery", (0.026, 0.048, 0.062))
    grip = material("Rubber grips", (0.035, 0.040, 0.044))

    arm.location.z = -0.215
    bpy.context.view_layer.update()
    knees, leg_lengths, bracket_bases = [], [], []
    for side, sign in (("L", 1), ("R", -1)):
        thigh, shin, foot = (pose[f"{bone}.{side}"] for bone in ("upperleg01", "lowerleg01", "foot"))
        point_bone(thigh, Vector((0.082 * sign, -1, 0.025)), endpoint=shin)
        knees.append(arm.matrix_world @ shin.head)
        leg_lengths.append((foot.head - shin.head).length)

        upper, lower, wrist = (pose[f"{bone}.{side}"] for bone in ("upperarm01", "lowerarm01", "wrist"))
        point_bone(upper, Vector((0.15 * sign, -0.08, -1)), endpoint=lower)
        forearm = Vector((0.12 * sign, -0.90, -0.31)).normalized()
        point_bone(lower, forearm, endpoint=wrist)
        rest_long = rest[f"finger3-1.{side}"].head_local - wrist.bone.head_local
        rest_thumb = rest[f"finger2-1.{side}"].head_local - rest[f"finger5-1.{side}"].head_local
        grasp = basis(forearm, Vector((0, 0, 1)))
        rotation = (grasp @ basis(rest_long, rest_thumb).inverted() @ wrist.bone.matrix_local.to_3x3()).to_4x4()
        rotation.translation = wrist.head
        wrist.matrix = rotation
        for finger in range(1, 6):
            for segment in range(1, 4):
                digit = pose[f"finger{finger}-{segment}.{side}"]
                digit.rotation_mode = "XYZ"
                curl = (20, 32, 23) if finger == 1 else (56, 70, 38)
                digit.rotation_euler.x = math.radians(curl[segment - 1])
        bpy.context.view_layer.update()
        center = arm.matrix_world @ wrist.head + forearm * 0.086 + grasp.col[2] * sign * 0.020
        top = center + grasp.col[1] * 0.065
        bottom = center - grasp.col[1] * 0.070
        cylinder(f"Handle.{side}", bottom, top, 0.016, grip)
        base = (bottom.x, bottom.y, 0.126)
        bracket_bases.append(base)
        cylinder(f"Handle bracket.{side}", bottom, base, 0.024, metal)

    knee = (knees[0] + knees[1]) / 2
    shin_length = sum(leg_lengths) / len(leg_lengths)
    seat_height = knee.z - 0.107
    box("Seat cushion", (0, -0.165, seat_height), (0.55, 0.51, 0.105), pad, 0.035)
    box("Seat support", (0, -0.135, seat_height - 0.063), (0.52, 0.55, 0.065), metal)
    box("Back cushion", (0, 0.109, seat_height + 0.295), (0.48, 0.090, 0.54), pad, 0.035)
    box("Back post", (0, 0.183, 0.56), (0.085, 0.081, 1.10), metal)
    box("Seat post", (0, -0.25, 0.31), (0.116, 0.134, 0.58), metal)
    box("Frame runner", (0, -0.24, 0.074), (0.15, 1.02, 0.10), metal)
    cylinder("Handle support crossbar", *bracket_bases, 0.025, metal)
    box("Rear stabilizer", (0, 0.17, 0.058), (0.83, 0.14, 0.07), metal)
    box("Front stabilizer", (0, -0.73, 0.058), (0.83, 0.14, 0.07), metal)
    box("Hinge upright", (-0.371, knee.y, (knee.z + 0.08) / 2), (0.080, 0.107, knee.z - 0.08), metal)
    box("Weight stack housing", (-0.53, 0.01, 0.57), (0.205, 0.38, 1.10), metal, 0.03)
    plates = [box(f"Weight plate {index + 1}", (-0.53, -0.182, 0.20 + index * 0.049),
                  (0.14, 0.016, 0.036), pad, 0.003) for index in range(9)]
    lifted = [(plate, plate.location.z) for plate in plates[4:]]
    cylinder("Static hinge", (-0.434, knee.y, knee.z), (-0.318, knee.y, knee.z), 0.079, pivot_mat)
    cylinder("Thigh restraint", (-0.322, knee.y + 0.128, knee.z + 0.1295),
             (0.32, knee.y + 0.128, knee.z + 0.1295), 0.053, pad)
    cylinder("Restraint bracket", (-0.372, knee.y, knee.z),
             (-0.372, knee.y + 0.128, knee.z + 0.1295), 0.023, metal)

    hinge = bpy.data.objects.new("Roller pivot", None)
    scene.collection.objects.link(hinge)
    hinge.location = (0, knee.y, knee.z)
    # Roller follows one rigid arc below/behind the distal calf.
    roller_y = -shin_length * 0.82
    roller_z = -0.0845
    roller = cylinder("Calf roller", (-0.316, roller_y, roller_z), (0.316, roller_y, roller_z), 0.048, pad, hinge)
    cylinder("Roller spindle", (-0.384, roller_y, roller_z), (-0.312, roller_y, roller_z), 0.020, pivot_mat, hinge)
    cylinder("Moving lever", (-0.373, 0, 0), (-0.373, roller_y, roller_z), 0.035, metal, hinge)

    scene.frame_start = 1
    scene.frame_end = len(data["degrees"])
    previous = {}
    min_flexion = min(data["degrees"])
    for frame, flex in enumerate(data["degrees"], start=1):
        angle = math.radians(flex)
        hinge.rotation_euler.x = angle
        hinge.keyframe_insert("rotation_euler", index=0, frame=frame)
        lift = math.radians(flex - min_flexion) * 0.061
        for plate, base_z in lifted:
            plate.location.z = base_z + lift
            plate.keyframe_insert("location", index=2, frame=frame)
        shin_axis = Vector((0, -math.cos(angle), -math.sin(angle)))
        for side in "LR":
            shin = pose[f"lowerleg01.{side}"]
            shin.rotation_mode = "QUATERNION"
            point_bone(shin, shin_axis, endpoint=pose[f"foot.{side}"])
            rotation = shin.rotation_quaternion.copy()
            if side in previous:
                rotation.make_compatible(previous[side])
            shin.rotation_quaternion = rotation
            previous[side] = rotation
            shin.keyframe_insert("rotation_quaternion", frame=frame)

    camera = bpy.data.objects.new("Leg curl camera", bpy.data.cameras.new("Leg curl camera"))
    scene.collection.objects.link(camera)
    camera.location = (3.4, -4.4, 1.58)
    camera.rotation_euler = (Vector((-0.15, -0.285, 0.73)) - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 2.45
    scene.camera = camera

    scene["exercise_id"] = "seated-leg-curl"
    scene["motion_source_sha256"] = data["video_sha256"]
    scene["roller_radius"] = (roller.location.y ** 2 + roller.location.z ** 2) ** 0.5
    scene["roller_pad_radius"] = 0.048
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

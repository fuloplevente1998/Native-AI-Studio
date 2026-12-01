"""Apply captured left/right elbow flexion to the TrainPilot pilot rig.

Usage: blender -b character.blend -t 3 --python build_curl_scene.py -- studio.blend motion.json scene.blend
"""
import json
import math
from pathlib import Path
import sys

import bpy
from mathutils import Matrix, Vector


def material(name, color, metallic=0.0):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*color, 1)
    mat.use_nodes = True
    shader = mat.node_tree.nodes["Principled BSDF"]
    shader.inputs["Base Color"].default_value = mat.diffuse_color
    shader.inputs["Metallic"].default_value = metallic
    shader.inputs["Roughness"].default_value = 0.32 if metallic else 0.44
    return mat


def dumbbell_part(radius, length, sides, mat, parent, x):
    bpy.ops.mesh.primitive_cylinder_add(vertices=sides, radius=radius, depth=length)
    part = bpy.context.object
    part.parent = parent
    part.location = (x, 0, 0)
    part.rotation_euler.y = math.pi / 2
    part.data.materials.append(mat)
    bevel = part.modifiers.new("Rounded edges", "BEVEL")
    bevel.width = 0.004
    bevel.segments = 2
    part.modifiers.new("Face normals", "WEIGHTED_NORMAL")


def point_bone(bone, direction):
    current = bone.matrix.copy()
    delta = (bone.tail - bone.head).rotation_difference(direction)
    result = (delta.to_matrix() @ current.to_3x3()).to_4x4()
    result.translation = current.translation
    bone.matrix = result
    bpy.context.view_layer.update()


def basis(long_axis, thumb):
    long_axis = long_axis.normalized()
    thumb = (thumb - long_axis * long_axis.dot(thumb)).normalized()
    return Matrix((long_axis, thumb, long_axis.cross(thumb))).transposed()


def main():
    studio, motion, output = (Path(arg) for arg in sys.argv[sys.argv.index("--") + 1:])
    data = json.loads(motion.read_text())
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    pose, rest = arm.pose.bones, arm.data.bones
    arm.animation_data_clear()
    with bpy.data.libraries.load(str(studio), link=False) as (source, target):
        target.objects = [name for name in source.objects if name.startswith("Area") or name == "Stúdiópadló"]
        target.worlds = ["Stúdió"]
    for obj in target.objects:
        scene.collection.objects.link(obj)
    scene.world = target.worlds[0]

    camera = bpy.data.objects.new("Curl Camera", bpy.data.cameras.new("Curl Camera"))
    scene.collection.objects.link(camera)
    camera.location = (1.45, -4.6, 1.18)
    camera.rotation_euler = (Vector((0, -0.07, 0.92)) - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 2.70
    scene.camera = camera

    steel = material("Grip steel", (0.32, 0.34, 0.37), 0.84)
    rubber = material("Dumbbell rubber", (0.034, 0.038, 0.042))
    scene.frame_start = 1
    scene.frame_end = len(data["L"]["degrees"])
    if scene.frame_end != len(data["R"]["degrees"]):
        raise ValueError("Both arms must have the same frame count")

    for side, sign in (("L", 1), ("R", -1)):
        upper = pose[f"upperarm01.{side}"]
        lower = pose[f"lowerarm01.{side}"]
        wrist = pose[f"wrist.{side}"]
        hand_direction = rest[f"finger3-1.{side}"].head_local - wrist.bone.head_local
        rest_thumb = rest[f"finger2-1.{side}"].head_local - rest[f"finger5-1.{side}"].head_local
        hand_rest = basis(hand_direction, rest_thumb)
        for finger in range(1, 6):
            for segment in range(1, 4):
                digit = pose[f"finger{finger}-{segment}.{side}"]
                digit.rotation_mode = "XYZ"
                # Close fingers around a rigid handle. Thumb is fitted separately.
                curls = (18, 28, 22) if finger == 1 else (56, 70, 38)
                digit.rotation_euler.x = math.radians(curls[segment - 1])
        for bone in (upper, lower, wrist):
            bone.rotation_mode = "QUATERNION"

        dumbbell = bpy.data.objects.new(f"Dumbbell.{side}", None)
        scene.collection.objects.link(dumbbell)
        dumbbell.rotation_mode = "QUATERNION"
        dumbbell.rotation_quaternion = (1, 0, 0, 0)
        dumbbell_part(0.013, 0.156, 24, steel, dumbbell, 0)
        for end in (-1, 1):
            dumbbell_part(0.061, 0.049, 6, rubber, dumbbell, end * 0.101)
        prior = {}
        for frame, flex in enumerate(data[side]["degrees"], start=1):
            # Keep the upper arms close to the torso. Timing and independent flexion
            # are measured, while the path and grip are constrained for this variant.
            radians = math.radians(flex)
            upper_axis = Vector((0.105 * sign, 0.022, -1)).normalized()
            bend = Vector((0, -1, 0))
            bend = (bend - upper_axis * upper_axis.dot(bend)).normalized()
            forearm = upper_axis * math.cos(radians) + bend * math.sin(radians)
            point_bone(upper, upper_axis)
            point_bone(lower, forearm)
            hand_basis = basis(forearm, Vector((sign, 0, 0)))
            orientation = (hand_basis @ hand_rest.inverted() @ wrist.bone.matrix_local.to_3x3()).to_4x4()
            orientation.translation = wrist.head
            wrist.matrix = orientation
            bpy.context.view_layer.update()

            thumb = hand_basis.col[1].copy()
            palm = hand_basis.col[2] * sign
            dumbbell.location = wrist.head + forearm * 0.085 + palm * 0.020
            dumbbell.rotation_quaternion = Vector((1, 0, 0)).rotation_difference(thumb * sign)
            dumbbell.keyframe_insert("location", frame=frame)
            dumbbell.keyframe_insert("rotation_quaternion", frame=frame)

            for bone in (upper, lower, wrist):
                rotation = bone.rotation_quaternion.copy()
                if bone.name in prior:
                    rotation.make_compatible(prior[bone.name])
                bone.rotation_quaternion = rotation
                prior[bone.name] = rotation
                bone.keyframe_insert("rotation_quaternion", frame=frame)

    scene["exercise_id"] = "db-curl"
    scene["motion_source_sha256"] = data["video_sha256"]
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

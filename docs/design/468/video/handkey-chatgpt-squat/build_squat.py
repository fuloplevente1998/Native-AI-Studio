"""Hand-keyed bodyweight and prisoner squat candidates; Blender QA required."""
import math
from pathlib import Path
import sys

import bpy
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "handkey-codex-barbell"))
from pilot_scene import load_studio, point_bone
from poses import FPS, sample
from build_close_grip import two_segment_joint

VARIANTS = {
    "bodyweight-squat": False,
    "prisoner-squat": True,
}
DEPTH = [(1, 0.), (10, 0.), (43, 1.), (53, 1.), (88, 0.), (97, 0.)]


def main():
    studio, output, exercise = sys.argv[sys.argv.index("--") + 1:]
    prisoner = VARIANTS[exercise]
    scene = bpy.context.scene
    arm = bpy.data.objects["TP_Athlete"]
    arm.animation_data_clear()
    load_studio(scene, Path(studio))
    pose = arm.pose.bones
    bpy.context.view_layer.update()
    origin = arm.location.copy()
    world = arm.matrix_world.copy()
    legs = {}
    for side, sign in (("L", 1), ("R", -1)):
        thigh, shin, foot = (pose[f"{name}.{side}"] for name in
                             ("upperleg01", "lowerleg01", "foot"))
        ankle = world @ foot.head
        ankle.x = sign * max(abs(ankle.x), 0.17)
        legs[side] = (thigh, shin, foot, ankle, world @ foot.matrix,
                      (shin.head-thigh.head).length, (foot.head-shin.head).length)
    for bone in pose:
        bone.rotation_mode = "QUATERNION"
    previous = {}
    frames = sample(DEPTH)
    scene.frame_start, scene.frame_end = 1, len(frames)
    for frame, depth in enumerate(frames, 1):
        arm.location = origin + Vector((0, 0.14*depth, -0.035-0.32*depth))
        arm.keyframe_insert("location", frame=frame)
        bpy.context.view_layer.update()
        world = arm.matrix_world.copy()
        local = world.inverted()
        for side, sign in (("L", 1), ("R", -1)):
            thigh, shin, foot, ankle, foot_rest, l1, l2 = legs[side]
            start = world @ thigh.head
            knee = two_segment_joint(start, ankle, l1, l2, Vector((0.18*sign,-1,0)))
            point_bone(thigh, local.to_3x3() @ (knee-start), endpoint=shin)
            point_bone(shin, local.to_3x3() @ (ankle-knee), endpoint=foot)
            if (world @ foot.head - ankle).length > 0.001:
                raise ValueError(f"Ankle drift at {frame}: {side}")
            transform = foot_rest.copy()
            transform.translation = ankle
            foot.matrix = local @ transform
            bpy.context.view_layer.update()
            upper, lower, wrist = (pose[f"{name}.{side}"] for name in
                                    ("upperarm01", "lowerarm01", "wrist"))
            if prisoner:
                # Elbows outward; hands beside the rear of the head, not pulling neck.
                target = pose["neck01"].head + Vector((0.10*sign,0.07,0.12))
                elbow = two_segment_joint(upper.head, target,
                    (lower.head-upper.head).length, (wrist.head-lower.head).length,
                    Vector((sign,-0.25,0.15)))
                point_bone(upper, elbow-upper.head, endpoint=lower)
                point_bone(lower, target-elbow, endpoint=wrist)
            else:
                point_bone(upper, Vector((0.12*sign,-1,-0.12)), endpoint=lower)
                point_bone(lower, Vector((0,-1,0.04)), endpoint=wrist)
            for bone in (thigh, shin, foot, upper, lower, wrist):
                q = bone.rotation_quaternion.copy()
                if bone.name in previous:
                    q.make_compatible(previous[bone.name])
                previous[bone.name] = q.copy()
                bone.rotation_quaternion = q
                bone.keyframe_insert("rotation_quaternion", frame=frame)
    camera = bpy.data.objects.new("Squat camera", bpy.data.cameras.new("Squat camera"))
    scene.collection.objects.link(camera)
    camera.location = (3.4,-4.6,1.9)
    camera.rotation_euler = (Vector((0,0,0.85))-camera.location).to_track_quat("-Z","Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 2.85
    scene.camera = camera
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 6
    scene.render.resolution_x = 512
    scene.render.resolution_y = 384
    scene.render.resolution_percentage = 100
    scene.render.fps = FPS
    scene.render.image_settings.file_format = "PNG"
    scene["exercise_id"] = exercise
    scene.frame_set(1)
    bpy.ops.wm.save_as_mainfile(filepath=str(Path(output).resolve()))


if __name__ == "__main__":
    main()

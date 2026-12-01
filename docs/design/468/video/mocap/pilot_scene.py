"""Geometry and rig helpers shared by the motion capture pilots."""

import bpy
from mathutils import Matrix


def material(name, color, metallic=0.0):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*color, 1)
    mat.use_nodes = True
    shader = mat.node_tree.nodes["Principled BSDF"]
    shader.inputs["Base Color"].default_value = mat.diffuse_color
    shader.inputs["Metallic"].default_value = metallic
    shader.inputs["Roughness"].default_value = 0.32 if metallic else 0.44
    return mat


def point_bone(bone, direction, endpoint=None):
    current = bone.matrix.copy()
    end = endpoint.head if endpoint is not None else bone.tail
    delta = (end - bone.head).rotation_difference(direction)
    result = (delta.to_matrix() @ current.to_3x3()).to_4x4()
    result.translation = current.translation
    bone.matrix = result
    bpy.context.view_layer.update()


def basis(long_axis, thumb):
    long_axis = long_axis.normalized()
    thumb = (thumb - long_axis * long_axis.dot(thumb)).normalized()
    return Matrix((long_axis, thumb, long_axis.cross(thumb))).transposed()


def load_studio(scene, studio):
    with bpy.data.libraries.load(str(studio), link=False) as (source, target):
        target.objects = [name for name in source.objects if name.startswith("Area") or name == "Stúdiópadló"]
        target.worlds = ["Stúdió"]
    for obj in target.objects:
        scene.collection.objects.link(obj)
    scene.world = target.worlds[0]

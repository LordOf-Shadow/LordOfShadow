#!/usr/bin/env python3
"""
Rigify-compatible 45-bone humanoid + finger + facial + hair/cloak skeleton
and 20 keyframe animation clips for LORD OF SHADOW characters.
"""
from __future__ import annotations

import math
from dataclasses import dataclass
from typing import Dict, List, Tuple

Vec3 = Tuple[float, float, float]
Quat = Tuple[float, float, float, float]  # x, y, z, w


@dataclass
class BoneDef:
    name: str
    parent: int  # -1 for root
    rest_world: Vec3


def quat_from_euler(rx: float, ry: float, rz: float) -> Quat:
    """Euler XYZ radians -> unit quaternion (x, y, z, w)."""
    cx, sx = math.cos(rx * 0.5), math.sin(rx * 0.5)
    cy, sy = math.cos(ry * 0.5), math.sin(ry * 0.5)
    cz, sz = math.cos(rz * 0.5), math.sin(rz * 0.5)
    return (
        sx * cy * cz + cx * sy * sz,
        cx * sy * cz - sx * cy * sz,
        cx * cy * sz + sx * sy * cz,
        cx * cy * cz - sx * sy * sz,
    )


def quat_to_mat4(q: Quat, t: Vec3) -> List[float]:
    """Column-major 4x4 matrix from unit quaternion (x,y,z,w) and translation."""
    x, y, z, w = q
    xx, yy, zz = x * x, y * y, z * z
    xy, xz, yz = x * y, x * z, y * z
    wx, wy, wz = w * x, w * y, w * z
    return [
        1 - 2 * (yy + zz), 2 * (xy + wz),     2 * (xz - wy),     0.0,
        2 * (xy - wz),     1 - 2 * (xx + zz), 2 * (yz + wx),     0.0,
        2 * (xz + wy),     2 * (yz - wx),     1 - 2 * (xx + yy), 0.0,
        t[0],              t[1],              t[2],              1.0,
    ]


def build_skeleton(
    height: float,
    shoulder_w: float,
    hip_w: float,
    pelvis_y_ratio: float = 0.535,
    neck_ratio: float = 0.84,
    head_ratio: float = 0.90,
) -> List[BoneDef]:
    """Create a 45-bone Rigify-compatible humanoid skeleton tailored to each character's anatomy."""
    pelvis_y = height * pelvis_y_ratio
    spine1_y = height * (pelvis_y_ratio + 0.075)
    spine2_y = height * (pelvis_y_ratio + 0.155)
    chest_y = height * (pelvis_y_ratio + 0.225)
    neck_y = height * neck_ratio
    head_y = height * head_ratio
    arm_y = height * (pelvis_y_ratio + 0.255)
    upper_arm_len = height * 0.165
    forearm_len = height * 0.145
    hand_len = height * 0.045
    knee_y = pelvis_y * 0.50
    ankle_y = height * 0.052

    bones: List[BoneDef] = []

    def add(name: str, parent_name: str | None, pos: Vec3) -> int:
        p_idx = -1 if parent_name is None else next(i for i, b in enumerate(bones) if b.name == parent_name)
        idx = len(bones)
        bones.append(BoneDef(name, p_idx, pos))
        return idx

    # Spine & Head (0..9)
    add("root", None, (0.0, 0.0, 0.0))
    add("pelvis", "root", (0.0, pelvis_y, 0.0))
    add("spine_01", "pelvis", (0.0, spine1_y, 0.0))
    add("spine_02", "spine_01", (0.0, spine2_y, 0.0))
    add("chest", "spine_02", (0.0, chest_y, 0.0))
    add("neck", "chest", (0.0, neck_y, 0.0))
    add("head", "neck", (0.0, head_y, 0.0))
    add("jaw", "head", (0.0, head_y + 0.015, 0.045))
    add("eye_l", "head", (0.032, head_y + 0.085, 0.072))
    add("eye_r", "head", (-0.032, head_y + 0.085, 0.072))

    # Arms + 5 fingers each (10..33)
    for side, sgn in (("l", 1.0), ("r", -1.0)):
        sh_x = sgn * (shoulder_w * 0.48)
        ua_x = sgn * (shoulder_w * 0.92)
        fa_x = ua_x + sgn * 0.015
        fa_y = arm_y - upper_arm_len
        hd_y = fa_y - forearm_len
        add(f"shoulder_{side}", "chest", (sh_x, arm_y, 0.0))
        add(f"upper_arm_{side}", f"shoulder_{side}", (ua_x, arm_y, 0.0))
        add(f"forearm_{side}", f"upper_arm_{side}", (fa_x, fa_y, 0.01))
        add(f"hand_{side}", f"forearm_{side}", (fa_x, hd_y, 0.02))
        finger_offsets = [
            ("thumb", 0.022, 0.024, 0.020),
            ("index", 0.016, 0.002, 0.032),
            ("middle", 0.005, -0.002, 0.036),
            ("ring", -0.007, 0.000, 0.032),
            ("pinky", -0.018, 0.006, 0.025),
        ]
        for fname, fx, fy, fz in finger_offsets:
            add(f"{fname}_{side}", f"hand_{side}", (fa_x + sgn * fx, hd_y - hand_len + fy, 0.02 + fz * 0.5))

    # Legs (34..41)
    for side, sgn in (("l", 1.0), ("r", -1.0)):
        hx = sgn * hip_w
        add(f"thigh_{side}", "pelvis", (hx, pelvis_y - 0.02, 0.0))
        add(f"calf_{side}", f"thigh_{side}", (hx * 0.96, knee_y, 0.01))
        add(f"foot_{side}", f"calf_{side}", (hx * 0.96, ankle_y, 0.0))
        add(f"toe_{side}", f"foot_{side}", (hx * 0.96, 0.02, 0.14))

    # Secondary cloth, hair & weapon sockets (42..45 -> 46 total bones)
    add("cloak_01", "chest", (0.0, chest_y + 0.06, -0.13))
    add("cloak_02", "cloak_01", (0.0, pelvis_y - 0.10, -0.22))
    add("hair_back", "head", (0.0, head_y + 0.04, -0.11))
    add("weapon_r", "hand_r", (-(shoulder_w * 0.92 + 0.015), arm_y - upper_arm_len - forearm_len - hand_len, 0.04))

    return bones


def bone_local_translation(bones: List[BoneDef], idx: int) -> Vec3:
    b = bones[idx]
    if b.parent < 0:
        return b.rest_world
    p = bones[b.parent]
    return (b.rest_world[0] - p.rest_world[0], b.rest_world[1] - p.rest_world[1], b.rest_world[2] - p.rest_world[2])


def inverse_bind_matrices_flat(bones: List[BoneDef]) -> List[float]:
    """Since rest pose rotations are identity, IBM is column-major translation(-rest_world)."""
    out: List[float] = []
    for b in bones:
        tx, ty, tz = b.rest_world
        out.extend([
            1.0, 0.0, 0.0, 0.0,
            0.0, 1.0, 0.0, 0.0,
            0.0, 0.0, 1.0, 0.0,
            -tx, -ty, -tz, 1.0,
        ])
    return out


# Keyframe helper: pose = dict[bone_name -> euler_xyz_radians], root_offset = Vec3
PoseDef = Dict[str, Tuple[float, float, float]]


def _cycle_clip(
    name: str,
    category: str,
    duration: float,
    samples: int,
    pose_fn,
    root_fn=None,
) -> dict:
    times = [round(duration * i / (samples - 1), 4) for i in range(samples)]
    rotations: Dict[str, List[Quat]] = {}
    translations: Dict[str, List[Vec3]] = {}
    for t in times:
        phase = (t / duration) * math.pi * 2.0
        pose = pose_fn(phase, t / duration)
        for bone_name, euler in pose.items():
            rotations.setdefault(bone_name, []).append(quat_from_euler(*euler))
        if root_fn is not None:
            translations.setdefault("pelvis", []).append(root_fn(phase, t / duration))
    return {
        "name": name,
        "category": category,
        "duration": duration,
        "times": times,
        "rotations": rotations,
        "translations": translations,
    }


def build_animation_clips(character_id: str) -> List[dict]:
    """Produce all 20 required animation clips (movement, combat, cinematic, and character special)."""
    clips: List[dict] = []

    # --- MOVEMENT (9) ---
    clips.append(_cycle_clip("Idle", "movement", 2.4, 9, lambda p, u: {
        "spine_01": (0.03 * math.sin(p), 0.0, 0.0),
        "chest": (0.04 * math.sin(p), 0.02 * math.cos(p), 0.0),
        "head": (-0.02 * math.sin(p), 0.05 * math.sin(p * 0.5), 0.0),
        "upper_arm_l": (0.06, 0.0, 0.14 + 0.02 * math.sin(p)),
        "upper_arm_r": (0.06, 0.0, -0.14 - 0.02 * math.sin(p)),
        "cloak_01": (0.10 + 0.06 * math.sin(p), 0.0, 0.02 * math.cos(p)),
        "cloak_02": (0.12 + 0.08 * math.sin(p - 0.6), 0.0, 0.0),
        "hair_back": (0.04 + 0.03 * math.sin(p - 0.4), 0.0, 0.0),
    }))

    clips.append(_cycle_clip("Walk", "movement", 1.1, 9, lambda p, u: {
        "pelvis": (0.03, 0.06 * math.sin(p), 0.03 * math.cos(p)),
        "spine_01": (0.05, -0.05 * math.sin(p), 0.0),
        "thigh_l": (0.48 * math.sin(p), 0.0, 0.0),
        "calf_l": (max(0.0, -0.52 * math.cos(p)), 0.0, 0.0),
        "thigh_r": (-0.48 * math.sin(p), 0.0, 0.0),
        "calf_r": (max(0.0, 0.52 * math.cos(p)), 0.0, 0.0),
        "upper_arm_l": (-0.36 * math.sin(p), 0.0, 0.12),
        "forearm_l": (-0.25, 0.0, 0.0),
        "upper_arm_r": (0.36 * math.sin(p), 0.0, -0.12),
        "forearm_r": (-0.25, 0.0, 0.0),
        "cloak_01": (0.22 + 0.08 * abs(math.sin(p)), 0.0, 0.04 * math.sin(p)),
        "cloak_02": (0.26 + 0.10 * math.sin(p - 0.5), 0.0, 0.0),
    }))

    clips.append(_cycle_clip("Run", "movement", 0.72, 9, lambda p, u: {
        "pelvis": (0.14, 0.08 * math.sin(p), 0.04 * math.cos(p)),
        "spine_02": (0.18, -0.09 * math.sin(p), 0.0),
        "thigh_l": (0.85 * math.sin(p), 0.0, 0.0),
        "calf_l": (0.25 + max(0.0, -0.85 * math.cos(p)), 0.0, 0.0),
        "thigh_r": (-0.85 * math.sin(p), 0.0, 0.0),
        "calf_r": (0.25 + max(0.0, 0.85 * math.cos(p)), 0.0, 0.0),
        "upper_arm_l": (-0.75 * math.sin(p), 0.0, 0.16),
        "forearm_l": (-0.75, 0.0, 0.0),
        "upper_arm_r": (0.75 * math.sin(p), 0.0, -0.16),
        "forearm_r": (-0.75, 0.0, 0.0),
        "cloak_01": (0.48 + 0.12 * math.sin(p), 0.0, 0.0),
        "cloak_02": (0.42 + 0.16 * math.sin(p - 0.6), 0.0, 0.0),
    }))

    clips.append(_cycle_clip("Sprint", "movement", 0.56, 9, lambda p, u: {
        "spine_02": (0.28, -0.12 * math.sin(p), 0.0),
        "thigh_l": (1.05 * math.sin(p), 0.0, 0.0),
        "calf_l": (0.30 + max(0.0, -1.05 * math.cos(p)), 0.0, 0.0),
        "thigh_r": (-1.05 * math.sin(p), 0.0, 0.0),
        "calf_r": (0.30 + max(0.0, 1.05 * math.cos(p)), 0.0, 0.0),
        "upper_arm_l": (-0.98 * math.sin(p), 0.0, 0.20),
        "upper_arm_r": (0.98 * math.sin(p), 0.0, -0.20),
        "cloak_01": (0.72 + 0.14 * math.sin(p), 0.0, 0.0),
    }))

    clips.append(_cycle_clip("Turn_Left", "movement", 0.65, 5, lambda p, u: {
        "pelvis": (0.0, 0.45 * math.sin(u * math.pi), 0.0),
        "head": (0.0, 0.35 * math.sin(u * math.pi), 0.0),
        "cloak_01": (0.20, -0.25 * math.sin(u * math.pi), 0.0),
    }))
    clips.append(_cycle_clip("Turn_Right", "movement", 0.65, 5, lambda p, u: {
        "pelvis": (0.0, -0.45 * math.sin(u * math.pi), 0.0),
        "head": (0.0, -0.35 * math.sin(u * math.pi), 0.0),
        "cloak_01": (0.20, 0.25 * math.sin(u * math.pi), 0.0),
    }))
    clips.append(_cycle_clip("Crouch", "movement", 1.2, 5, lambda p, u: {
        "spine_01": (0.34, 0.0, 0.0),
        "thigh_l": (-0.75, 0.0, 0.08),
        "calf_l": (1.15, 0.0, 0.0),
        "thigh_r": (-0.75, 0.0, -0.08),
        "calf_r": (1.15, 0.0, 0.0),
        "head": (-0.28, 0.0, 0.0),
        "cloak_01": (0.42, 0.0, 0.0),
    }))
    clips.append(_cycle_clip("Jump", "movement", 0.75, 5, lambda p, u: {
        "thigh_l": (-0.45 * math.sin(u * math.pi), 0.0, 0.0),
        "calf_l": (0.65 * math.sin(u * math.pi), 0.0, 0.0),
        "thigh_r": (-0.25 * math.sin(u * math.pi), 0.0, 0.0),
        "upper_arm_l": (-0.85 * math.sin(u * math.pi), 0.0, 0.35),
        "upper_arm_r": (-0.85 * math.sin(u * math.pi), 0.0, -0.35),
        "cloak_01": (0.58 * math.sin(u * math.pi), 0.0, 0.0),
    }))
    clips.append(_cycle_clip("Land", "movement", 0.55, 5, lambda p, u: {
        "spine_01": (0.28 * math.sin(u * math.pi), 0.0, 0.0),
        "thigh_l": (-0.42 * math.sin(u * math.pi), 0.0, 0.0),
        "calf_l": (0.65 * math.sin(u * math.pi), 0.0, 0.0),
        "thigh_r": (-0.42 * math.sin(u * math.pi), 0.0, 0.0),
        "calf_r": (0.65 * math.sin(u * math.pi), 0.0, 0.0),
    }))

    # --- COMBAT (7) ---
    clips.append(_cycle_clip("Attack_Light", "combat", 0.58, 7, lambda p, u: {
        "chest": (0.14 * math.sin(u * math.pi), -0.55 * math.sin(u * math.pi * 2.0), 0.0),
        "upper_arm_r": (-1.35 * math.sin(u * math.pi), 0.35 * math.cos(u * math.pi), -0.42),
        "forearm_r": (-0.35, 0.0, 0.0),
        "upper_arm_l": (-0.35, 0.0, 0.28),
        "cloak_01": (0.45 * math.sin(u * math.pi), 0.35 * math.sin(u * math.pi), 0.0),
    }))
    clips.append(_cycle_clip("Attack_Heavy", "combat", 0.92, 9, lambda p, u: {
        "spine_02": (0.26 * math.sin(u * math.pi), -0.75 * math.cos(u * math.pi), 0.0),
        "upper_arm_r": (-1.95 * (1.0 - u), 0.20, -0.55),
        "forearm_r": (-0.28, 0.0, 0.0),
        "thigh_l": (-0.42 * math.sin(u * math.pi), 0.0, 0.0),
        "thigh_r": (0.28 * math.sin(u * math.pi), 0.0, 0.0),
        "cloak_01": (0.60 * math.sin(u * math.pi), 0.0, 0.0),
    }))
    clips.append(_cycle_clip("Attack_Combo", "combat", 1.35, 11, lambda p, u: {
        "chest": (0.16, 0.85 * math.sin(p * 1.5), 0.0),
        "upper_arm_r": (-1.25 - 0.55 * math.sin(p * 1.5), 0.45 * math.cos(p * 1.5), -0.35),
        "upper_arm_l": (-0.65 * math.sin(p), 0.0, 0.38),
        "cloak_01": (0.52, 0.32 * math.sin(p), 0.0),
    }))
    clips.append(_cycle_clip("Block", "combat", 0.80, 5, lambda p, u: {
        "chest": (0.12, 0.35, 0.0),
        "upper_arm_r": (-1.05, 0.55, -0.35),
        "forearm_r": (-1.05, 0.0, 0.25),
        "upper_arm_l": (-0.85, -0.35, 0.25),
        "forearm_l": (-0.95, 0.0, 0.0),
    }))
    clips.append(_cycle_clip("Dodge", "combat", 0.62, 7, lambda p, u: {
        "pelvis": (0.35 * math.sin(u * math.pi), 0.0, 0.48 * math.sin(u * math.pi)),
        "spine_01": (0.28 * math.sin(u * math.pi), 0.0, 0.0),
        "thigh_l": (-0.55 * math.sin(u * math.pi), 0.0, 0.20),
        "thigh_r": (0.35 * math.sin(u * math.pi), 0.0, -0.20),
        "cloak_01": (0.78 * math.sin(u * math.pi), 0.38 * math.sin(u * math.pi), 0.0),
    }))
    clips.append(_cycle_clip("Hit_Reaction", "combat", 0.50, 5, lambda p, u: {
        "spine_02": (-0.42 * math.sin(u * math.pi), 0.22 * math.sin(u * math.pi), 0.0),
        "head": (-0.36 * math.sin(u * math.pi), 0.25 * math.sin(u * math.pi), 0.0),
        "upper_arm_l": (-0.45 * math.sin(u * math.pi), 0.0, 0.42),
        "upper_arm_r": (-0.45 * math.sin(u * math.pi), 0.0, -0.42),
    }))
    clips.append(_cycle_clip("Death", "combat", 1.25, 7, lambda p, u: {
        "pelvis": (-1.35 * u, 0.0, 0.15 * u),
        "spine_01": (-0.25 * u, 0.0, 0.0),
        "head": (-0.20 * u, 0.35 * u, 0.0),
        "upper_arm_l": (-0.45 * u, 0.0, 0.85 * u),
        "upper_arm_r": (-0.45 * u, 0.0, -0.85 * u),
    }))

    # --- CINEMATIC (5) ---
    clips.append(_cycle_clip("Talking", "cinematic", 1.8, 9, lambda p, u: {
        "head": (0.06 * math.sin(p), 0.10 * math.sin(p * 0.5), 0.03 * math.cos(p)),
        "jaw": (0.18 * abs(math.sin(p * 3.0)), 0.0, 0.0),
        "upper_arm_r": (-0.55 + 0.12 * math.sin(p), 0.0, -0.25),
        "forearm_r": (-0.65 + 0.18 * math.cos(p), 0.0, 0.0),
    }))
    clips.append(_cycle_clip("Look_Around", "cinematic", 2.4, 9, lambda p, u: {
        "head": (0.04 * math.sin(p * 2.0), 0.52 * math.sin(p), 0.0),
        "neck": (0.0, 0.18 * math.sin(p), 0.0),
        "eye_l": (0.0, 0.15 * math.sin(p), 0.0),
        "eye_r": (0.0, 0.15 * math.sin(p), 0.0),
    }))
    clips.append(_cycle_clip("Head_Turn", "cinematic", 1.2, 5, lambda p, u: {
        "head": (0.0, 0.65 * math.sin(u * math.pi), 0.0),
    }))
    clips.append(_cycle_clip("Royal_Pose", "cinematic", 2.0, 7, lambda p, u: {
        "chest": (-0.08 + 0.02 * math.sin(p), 0.12, 0.0),
        "head": (-0.04, -0.10, 0.0),
        "upper_arm_r": (-0.42, 0.18, -0.28),
        "forearm_r": (-0.75, 0.0, 0.0),
        "upper_arm_l": (0.08, 0.0, 0.22),
        "cloak_01": (0.16 + 0.05 * math.sin(p), 0.0, 0.0),
    }))

    # --- SPECIAL ABILITY (character-unique) ---
    if character_id == "blue_sorceress":
        clips.append(_cycle_clip("Cast_Special", "special", 1.6, 9, lambda p, u: {
            "spine_02": (-0.12 * math.sin(u * math.pi), 0.22 * math.sin(u * math.pi), 0.0),
            "upper_arm_l": (-1.45 * math.sin(u * math.pi), 0.25, 0.35),
            "forearm_l": (-0.35, 0.0, 0.0),
            "upper_arm_r": (-0.85 * math.sin(u * math.pi), -0.15, -0.45),
            "head": (-0.10 * math.sin(u * math.pi), 0.0, 0.0),
            "cloak_01": (0.45 * math.sin(u * math.pi), 0.0, 0.12 * math.sin(p)),
            "hair_back": (0.35 * math.sin(u * math.pi), 0.0, 0.0),
        }))
    elif character_id == "shadow_sorceress":
        clips.append(_cycle_clip("Cast_Special", "special", 1.5, 9, lambda p, u: {
            "spine_02": (0.20 * math.sin(u * math.pi), -0.35 * math.sin(u * math.pi), 0.0),
            "upper_arm_r": (-1.55 * math.sin(u * math.pi), 0.35, -0.48),
            "upper_arm_l": (-1.05 * math.sin(u * math.pi), -0.25, 0.55),
            "thigh_l": (-0.42 * math.sin(u * math.pi), 0.0, 0.12),
            "calf_l": (0.52 * math.sin(u * math.pi), 0.0, 0.0),
            "cloak_01": (0.65 * math.sin(u * math.pi), 0.20 * math.sin(p), 0.0),
        }))
    elif character_id == "crimson_warrior":
        clips.append(_cycle_clip("Cast_Special", "special", 1.4, 9, lambda p, u: {
            "chest": (0.18, -0.95 * math.sin(u * math.pi * 2.0), 0.0),
            "upper_arm_r": (-1.85 * math.sin(u * math.pi), 0.65 * math.cos(p), -0.45),
            "forearm_r": (-0.25, 0.0, 0.0),
            "upper_arm_l": (-0.75 * math.sin(u * math.pi), 0.0, 0.45),
            "thigh_l": (-0.55 * math.sin(u * math.pi), 0.0, 0.0),
            "thigh_r": (0.35 * math.sin(u * math.pi), 0.0, 0.0),
            "cloak_01": (0.72 * math.sin(u * math.pi), -0.35 * math.sin(p), 0.0),
        }))
    else:  # shadow_king
        clips.append(_cycle_clip("Cast_Special", "special", 1.8, 9, lambda p, u: {
            "chest": (-0.18 * math.sin(u * math.pi), 0.25 * math.sin(u * math.pi), 0.0),
            "upper_arm_r": (-1.75 * math.sin(u * math.pi), 0.18, -0.45),
            "forearm_r": (-0.25, 0.0, 0.0),
            "upper_arm_l": (-1.15 * math.sin(u * math.pi), -0.20, 0.55),
            "head": (-0.16 * math.sin(u * math.pi), 0.0, 0.0),
            "cloak_01": (0.58 * math.sin(u * math.pi), 0.0, 0.0),
        }))

    return clips

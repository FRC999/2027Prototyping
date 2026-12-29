"""Team 999 static calibration. No NetworkTables connection or control output."""
import argparse
import base64
from collections import defaultdict
from dataclasses import dataclass, replace
import gzip
import json
from pathlib import Path

import cv2
import numpy as np
from scipy.optimize import least_squares
from scipy.spatial.transform import Rotation

VERSION = "1.0"
BOOTSTRAPS = 100
MIN_GROUPS_FOR_INTERVAL = 6
PAIRS = [(17, 28), (18, 27), (19, 20), (21, 24), (25, 26), (29, 30), (31, 32)]
# NWU camera vectors to OpenCV right, down, forward. PhotonVision TargetModel vertex order.
CV = np.array([[0., -1., 0.], [0., 0., -1.], [1., 0., 0.]])
VERTICES = np.array([[0., -1, -1], [0., 1, -1], [0., 1, 1], [0., -1, 1]])
UNITS = np.array([1000.] * 3 + [180 / np.pi] * 3)


def rot(angles):
    return Rotation.from_euler("xyz", angles).as_matrix()


def center(req, field):
    """Laser corner in meters. Roll and pitch of the bare chassis assumed zero."""
    corner = req["corner"]
    if corner not in ("FL", "FR", "RL", "RR") or req["heading"] not in (0, 90, -90, 180):
        raise ValueError("Invalid corner or heading")
    yaw = np.deg2rad(req["heading"])
    delta = [field["frameLength"] * (.5 if corner[0] == "F" else -.5),
             field["frameWidth"] * (.5 if corner[1] == "L" else -.5), 0.]
    xyz = np.array([req["x"], req["y"], 0.]) - rot([0, 0, yaw]) @ delta
    return np.round(xyz, 9), yaw


def recover(path):
    """Reassemble complete snapshots, then merge later auto-captures by UUID."""
    from wpiutil.log import DataLogReader
    reader = DataLogReader(str(path))
    keys, pending, sessions = {}, {}, {}
    incomplete = set()
    for rec in reader:
        if rec.isStart():
            data = rec.getStartData()
            keys[data.entry] = data.name
            continue
        if rec.isControl():
            continue
        name = keys.get(rec.getEntry(), "")
        if name.endswith("/Calibration/StaticCamera/Capture"):
            raw = rec.getString()
            if not raw:
                continue
            uid, encoded = raw.split(":", 1)
            cap = json.loads(gzip.decompress(base64.b64decode(encoded.replace(":", ""))))
            req = cap["request"]
            sid = req["session"]
            doc = sessions.setdefault(sid, {"schema": 1, "session": sid, "captures": [],
                                            "excluded": [], "heights": req.get("heights", []),
                                            "names": req.get("names", [c["name"] for c in cap["cameras"]]),
                                            "noise": req.get("noise", {})})
            if not any(c["request"]["id"] == uid for c in doc["captures"]):
                doc["captures"].append(cap)
                doc.pop("results", None)
                doc["heights"] = req.get("heights", doc["heights"])
        elif name.endswith("/Calibration/StaticCamera/Snapshot") and rec.getString():
            packet = json.loads(rec.getString())
            uid = packet["id"]
            parts = pending.setdefault(uid, {})
            parts[packet["part"]] = packet["chunk"]
            incomplete.add(uid)
            if len(parts) == packet["total"]:
                encoded = "".join(parts[i] for i in range(len(parts)))
                doc = json.loads(gzip.decompress(base64.b64decode(encoded)))
                sid = doc["session"]
                sessions[sid] = doc
                incomplete.discard(uid)
    if not sessions:
        raise ValueError("No complete camera records. Check for an incomplete save or another WPILOG.")
    if incomplete:
        print("Incomplete snapshot ignored. Using complete records only.")
    return sessions


@dataclass
class View:
    group: tuple
    tag: int
    points: np.ndarray
    pixels: np.ndarray
    ray: np.ndarray
    range_m: float | None
    scatter: float
    validation: bool


def observations(doc, slot):
    views, issues = [], []
    reference = None
    excluded = set(doc["excluded"])
    for cap in doc["captures"]:
        req, field = cap["request"], cap["field"]
        cam = cap["cameras"][slot]
        if req["id"] in excluded or not cam["frames"]:
            continue
        k, d = np.array(cam.get("K", []), float), np.array(cam.get("D", []), float)
        if (k.size != 9 or d.size not in (4, 5, 8, 12, 14) or not np.isfinite(k).all()
                or not np.isfinite(d).all() or min(k[0], k[4]) <= 0):
            issues.append("Missing intrinsics in " + req["id"][:8])
            continue
        identity = (field, cam["name"], k.tolist(), d.tolist())
        if reference is None:
            reference = identity
        if reference != identity:
            raise ValueError("Mixed field, lens calibration or camera names. Separate these captures.")
        origin, yaw = center(req, field)
        group = (*origin[:2], yaw)
        grouped = defaultdict(list)
        for frame in cam["frames"]:
            for obs in frame["tags"]:
                if len(obs["uv"]) == 8 and np.isfinite(np.array(obs["uv"], float)).all():
                    grouped[obs["id"]].append(obs)
        for tid, samples in grouped.items():
            pose = field["tags"][str(tid)]
            world = VERTICES @ rot(pose[3:]).T * field["tagSize"] / 2 + pose[:3]
            points = (world - origin) @ rot([0, 0, yaw])
            raw = np.array([s["uv"] for s in samples], float).reshape(-1, 4, 2)
            pix = np.median(raw, axis=0)
            # Intersect diagonals in undistorted image space. Avoid the biased pixel-box center.
            xy = cv2.undistortPoints(pix, k.reshape(3, 3), d).reshape(4, 2)
            a, b, c, e = np.column_stack([xy, np.ones(4)])
            ray = np.cross(np.cross(a, c), np.cross(b, e))
            if abs(ray[2]) < 1e-12:
                continue
            ray = CV.T @ (ray / ray[2])
            ranges = [s["range"] for s in samples if s.get("range", 0) > 0]
            views.append(View(group, tid, points, pix, ray/np.linalg.norm(ray),
                              float(np.median(ranges)) if ranges else None,
                              float(np.median(np.linalg.norm(raw-pix, axis=2))),
                              req.get("validation", False)))
    if not views:
        raise ValueError("; ".join(issues) or "No usable surveyed tag corners")
    field, name, k, d = reference
    return views, field, name, np.reshape(k, (3, 3)), np.array(d), issues


def fit(rows, k, d, seed, height=None, bearings=False):
    """Fit one transform to many stationary observations in robot coordinates."""
    xyz = np.concatenate([v.points for v in rows])
    uv = np.concatenate([v.pixels for v in rows])
    middle = xyz.reshape(-1, 4, 3).mean(axis=1)
    rays = np.array([v.ray for v in rows])
    def residual(p):
        R = rot(p[3:])
        if bearings:
            direction = (middle - p[:3]) @ R
            predicted = direction / np.maximum(1e-10, np.linalg.norm(direction, axis=1)[:, None])
            errors = (predicted - rays) * np.mean([k[0, 0], k[1, 1]])
        else:
            camera = (xyz - p[:3]) @ R @ CV.T
            pixels = cv2.projectPoints(camera, np.zeros(3), np.zeros(3), k, d)[0]
            errors = pixels.reshape(-1, 2) - uv
        if height is not None:
            return np.append(errors, (p[2]-height[0])/height[1])
        return errors.ravel()
    solution = least_squares(residual, seed, loss="soft_l1", x_scale="jac", max_nfev=120)
    p = solution.x
    if not solution.success or np.linalg.matrix_rank(solution.jac) < 6:
        raise ValueError("Underdetermined fit. Vary viewing directions and distances.")
    if np.any(((middle - p[:3]) @ rot(p[3:]))[:, 0] <= 0):
        raise ValueError("Target behind fitted camera. Check slot and surveyed pose.")
    p[3:] = np.arctan2(np.sin(p[3:]), np.cos(p[3:]))
    return p


def delta(p, base):
    diff = p - base
    diff[3:] = np.arctan2(np.sin(diff[3:]), np.cos(diff[3:]))
    return diff * UNITS


def intervals(views, groups, k, d, free, repetitions, noise):
    # Resample complete robot placements, including all tags observed at each placement.
    if len(groups) < MIN_GROUPS_FOR_INTERVAL or repetitions < 10:
        return {}
    rng = np.random.default_rng(999)
    draws = []
    for _ in range(repetitions):
        rows = []
        # One shared tag-center error per survey landmark, one pose error per laser placement.
        shifts = {v.tag: rng.normal(0, noise.get("tagMm", 0)/1000, 3) for v in views}
        blocks = []
        for g in groups:
            offset = np.r_[rng.normal(0, noise.get("cornerMm", 0)/1000, 2), 0.]
            turn = rng.normal(0, np.deg2rad(noise.get("headingDeg", 0)))
            blocks.append([replace(v, points=(v.points + (shifts[v.tag]-offset)
                           @ rot([0,0,g[2]])) @ rot([0,0,turn])) for v in views if v.group == g])
        for j in rng.integers(0, len(groups), len(groups)):
            rows.extend(blocks[j])
        if len({v.group for v in rows}) < 3:
            continue
        try:
            draws.append(delta(fit(rows, k, d, free), free))
        except (ValueError, np.linalg.LinAlgError):
            continue
    if len(draws) < .8 * repetitions:
        return {"warning": "Unstable resampling. Collect more diverse positions."}
    cov = np.cov(draws, rowvar=False)
    return {"samples": len(draws), "covariance": cov.tolist(),
            "interval95": (np.percentile(draws, [2.5, 97.5], axis=0)+free*UNITS).tolist(),
            "sigma": np.sqrt(np.diag(cov)).tolist()}


def initial_mount(rows, field, slot):
    """Height seed from the approximate mount angles and observed rays, no manual height."""
    angles = np.deg2rad([0., field["pitch"], field["yaw"][slot]])
    xy = field["xy"][slot]
    heights = []
    for v in rows:
        direction = rot(angles) @ v.ray
        mid = v.points.mean(axis=0)
        if np.linalg.norm(direction[:2]) > 1e-9:
            heights.append(mid[2] - direction[2]*np.linalg.norm(mid[:2]-xy)/np.linalg.norm(direction[:2]))
    if not heights:
        raise ValueError("Need a nonvertical sight line")
    return np.r_[xy, np.median(heights), angles]


def solve_camera(doc, slot, repetitions):
    all_rows, field, name, k, d, issues = observations(doc, slot)
    reserved = {v.group for v in all_rows if v.validation}
    # Repeats at the same reserved placement must stay out of the training set.
    rows = [v for v in all_rows if v.group not in reserved]
    groups = sorted({v.group for v in rows})
    if len(groups) < 2:
        raise ValueError("Only one placement. Capture another position.")
    seed = initial_mount(rows, field, slot)
    free = fit(rows, k, d, seed)
    result = dict(name=name, free=(free*UNITS).tolist(), positions=len(groups),
                  ids=sorted({v.tag for v in rows}), issues=issues,
                  medianScatterPx=float(np.median([v.scatter for v in rows])))
    if len({v.tag for v in rows}) == 1:
        issues.append("One landmark only. Try another tag pair for a survey cross-check.")
    if not any(v.tag in (21, 24) for v in rows):
        issues.append("Try the high tags 21 and 24 for additional elevation spread.")
    measured = doc.get("heights", [])
    if slot < len(measured) and measured[slot] and measured[slot][0] is not None:
        z, sigma = measured[slot]
        result["heightDifferenceMm"] = free[2]*1000-z
        if sigma and sigma > 0:
            assisted = fit(rows, k, d, free, np.array([z, sigma])/1000)
            result["assisted"] = (assisted*UNITS).tolist()
    try:
        result["bearing"] = (fit(rows, k, d, seed, bearings=True)*UNITS).tolist()
    except ValueError:
        issues.append("Bearings alone are underdetermined")
    result.update(intervals(rows, groups, k, d, free, repetitions, doc.get("noise", {})))
    # Omit entire placements, then estimate the unseen robot center from known heading and tag rays.
    checks, independent = [], []
    for group in groups + sorted(reserved):
        train = [v for v in rows if v.group != group]
        if len({v.group for v in train}) < 2:
            continue
        try:
            mount = free if group in reserved else fit(train, k, d, initial_mount(train, field, slot))
        except ValueError:
            continue
        held = [v for v in all_rows if v.group == group]
        world = np.concatenate([v.points for v in held]) @ rot([0,0,group[2]]).T + [*group[:2],0.]
        uv = np.concatenate([v.pixels for v in held])
        def projection(robot_xy):
            robot = (world - np.r_[robot_xy,0.]) @ rot([0,0,group[2]])
            cam = (robot-mount[:3]) @ rot(mount[3:]) @ CV.T
            return (cv2.projectPoints(cam, np.zeros(3), np.zeros(3), k, d)[0].reshape(-1,2)-uv).ravel()
        # Linear intersection of each observed ray with the known robot floor constraint.
        rays = np.array([v.ray for v in held]) @ rot(mount[3:]).T @ rot([0,0,group[2]]).T
        A = np.array([np.eye(3)-np.outer(u,u) for u in rays])
        rhs = world.reshape(-1,4,3).mean(axis=1)-rot([0,0,group[2]]) @ mount[:3]
        init = np.linalg.lstsq(A[:,:,:2].reshape(-1,2), np.einsum("ijk,ik->ij",A,rhs).ravel(),rcond=None)[0]
        estimated = least_squares(projection, init, loss="soft_l1")
        if estimated.success:
            target = independent if group in reserved else checks
            target.append({"position":group, "xyErrorMm":float(1000*np.linalg.norm(estimated.x-group[:2])),
                           "errorPx":float(np.sqrt(np.mean(projection(group[:2])**2)))})
    result["heldOut"] = independent
    result["validation"] = checks
    result["omissions"] = []
    for ids in [(x,) for x in result["ids"]] + PAIRS:
        subset = [v for v in rows if v.tag not in ids]
        if len(subset) == len(rows) or len({v.group for v in subset}) < 2:
            continue
        try:
            shift = delta(fit(subset, k, d, initial_mount(subset, field, slot)), free)
            result["omissions"].append(dict(ids=ids, change=shift.tolist()))
        except ValueError:
            continue
    result["rangeChecks"] = [
        dict(tag=v.tag, position=v.group, reportedM=v.range_m,
             geometricM=float(np.linalg.norm(v.points.mean(axis=0)-free[:3])))
        for v in rows if v.range_m is not None]
    return result


def solve(doc, repeats=BOOTSTRAPS):
    out = {"version":VERSION, "units":"mm, degrees", "bootstrapRequested":repeats, "cameras":[]}
    for i in range(len(doc["captures"][0]["cameras"])):
        try:
            out["cameras"].append(solve_camera(doc, i, repeats))
        except (ValueError, KeyError, IndexError, TypeError, cv2.error, np.linalg.LinAlgError) as error:
            out["cameras"].append({"error":str(error)})
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("input", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--session")
    parser.add_argument("--extract", action="store_true")
    args = parser.parse_args()
    if args.input.resolve() == args.output.resolve():
        parser.error("Choose a separate output file")
    if args.input.suffix.lower() == ".wpilog":
        sessions = recover(args.input)
        if len(sessions) > 1 and not args.session:
            parser.error("Select --session from " + ", ".join(sessions))
        doc = sessions[args.session] if args.session else next(iter(sessions.values()))
    else:
        doc = json.loads(args.input.read_text(encoding="utf-8-sig"))
    if not args.extract:
        doc["results"] = solve(doc)
    args.output.write_text(json.dumps(doc, allow_nan=False, indent=2), encoding="utf-8")


if __name__ == "__main__":
    main()

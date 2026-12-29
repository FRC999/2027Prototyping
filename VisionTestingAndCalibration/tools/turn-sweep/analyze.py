"""Replay Team 999's Camera turn sweep offline. Requires robotpy-wpiutil from the camera venv."""

import argparse
import bisect
import collections
import csv
from dataclasses import dataclass
import gzip
import math
from pathlib import Path
import statistics
import struct

from wpiutil.log import DataLogReader

CAMERAS = ("03", "02", "10", "01")
BANDS = (0, 10, 20, 25, 30, 35, 40, 45, 60, 75, 90, 100, 120, 130, 180, 240, 300, 360, math.inf)
DRIVE = "Drive/"
GYRO = DRIVE + "GyroYawRateDegreesPerSecond"
OK = DRIVE + "GyroYawRateSignalOK"
LEG = "TurnSweep/Leg"
STATUS = "TurnSweep/Status"
TARGET = "TurnSweep/SignedRateDegPerSec"
PROFILE = "DriveToPose/Controller/ProfileOmegaDegreesPerSecond"


def read_loops(path):
    """AdvantageKit stores deltas. Carry unchanged values into each new FPGA loop."""
    data = gzip.decompress(path.read_bytes()) if path.suffix == ".gz" else None
    log = DataLogReader(memoryview(data), path.name) if data is not None else DataLogReader(str(path))
    if not log.isValid():
        raise ValueError("Invalid WPILOG")
    readers = {
        "Timestamp": lambda r: r.getTimestamp() / 1e6,
        "DriverStation/Enabled": lambda r: r.getBoolean(),
        "DriverStation/Autonomous": lambda r: r.getBoolean(),
        LEG: lambda r: r.getInteger(),
        STATUS: lambda r: r.getString(),
        TARGET: lambda r: r.getDouble(),
        GYRO: lambda r: r.getDouble(),
        OK: lambda r: r.getBoolean(),
        PROFILE: lambda r: r.getDouble(),
        DRIVE + "Speeds": lambda r: math.hypot(*struct.unpack_from("<dd", r.getRaw())),
    }
    for i in range(len(CAMERAS)):
        prefix = f"Vision/Camera{i}/"
        readers[prefix + "SweepFrames"] = lambda r: r.getIntegerArray()
        readers[prefix + "AcceptedFrames"] = lambda r: r.getInteger()
        # The trial submits only the newest solve in each batch. Timestamp is the first double.
        readers[prefix + "PoseObservations"] = lambda r: (
            struct.unpack_from("<d", r.getRaw())[0] if r.getSize() else None
        )
    keys, state, loops = {}, {}, []
    for record in log:
        if record.isStart():
            entry = record.getStartData()
            name = entry.name.removeprefix("/RealOutputs").lstrip("/")
            if name in readers:
                keys[entry.entry] = name
        elif not record.isControl() and record.getEntry() in keys:
            name = keys[record.getEntry()]
            if name == "Timestamp" and "Timestamp" in state:
                loops.append(state.copy())
            state[name] = readers[name](record)
    if state:
        loops.append(state)
    if not loops or set(readers) - state.keys():
        raise ValueError("Expected a full Team 999 sweep log with all four camera channels")
    return loops


@dataclass(frozen=True)
class Frame:
    leg: int
    camera: str
    measured: float
    target: float
    profile: float
    visible: bool
    multi: bool
    accepted: bool


def moving_frames(loops):
    """Use the pre-capture translation sample and interpolate gyro speed at image time."""
    times = [row["Timestamp"] for row in loops]
    if any(t > u for t, u in zip(times, times[1:])):
        raise ValueError("Analyze one continuous FPGA clock at a time")
    seen, previous, exclusions = set(), {}, collections.Counter()
    missing = collections.Counter()
    frames = []
    for row in loops:
        if not (row.get("DriverStation/Enabled") and row.get("DriverStation/Autonomous")):
            continue
        for index, camera in enumerate(CAMERAS):
            prefix = f"Vision/Camera{index}/"
            batch = row.get(prefix + "SweepFrames", ())
            if len(batch) % 4:
                raise ValueError("Incomplete camera result group")
            for start in range(0, len(batch), 4):
                micros, sequence, targets, multi = batch[start:start+4]
                key = (camera, sequence, micros)
                if key in seen:
                    exclusions["duplicate"] += 1
                    continue
                seen.add(key)
                if camera in previous and sequence > previous[camera] + 1:
                    missing[camera] += sequence - previous[camera] - 1
                previous[camera] = sequence
                capture = micros / 1e6
                i = bisect.bisect_left(times, capture)
                if i == 0 or i == len(times) or not -0.005 <= row["Timestamp"] - capture <= 0.4:
                    exclusions["time"] += 1
                    continue
                before, after = loops[i-1], loops[i]
                dt = times[i] - times[i-1]
                if not 0 < dt <= 0.080 or not before.get(OK) or not after.get(OK):
                    exclusions["gyro"] += 1
                    continue
                leg = before.get(LEG, 0)
                # Ignore staging, stationary alignment, pauses and final in-place heading correction.
                if leg not in (2, 3) and not (leg >= 5 and before.get(TARGET)):
                    continue
                if before.get(STATUS, "").startswith(("Pause", "Stopped", "Interrupted", "Complete")):
                    continue
                if not 0.4 <= before[DRIVE + "Speeds"] <= 0.7:
                    continue
                fraction = (capture - times[i-1]) / dt
                rate = before[GYRO] + fraction * (after[GYRO] - before[GYRO])
                stamp = row.get(prefix + "PoseObservations")
                accepted = bool(row.get(prefix + "AcceptedFrames") and stamp is not None
                                and abs(stamp - capture) < 0.00001)
                frames.append(Frame(leg, camera, abs(rate), before[TARGET], before[PROFILE],
                                    targets > 0, bool(multi), accepted))
    if not frames:
        raise ValueError("No usable camera sweep passes in this log")
    print("Timing/gyro exclusions:", dict(exclusions), "sequence gaps:", dict(missing))
    return frames


def summary(rows):
    def percent(samples, field):
        if not samples:
            return ""
        return round(100 * sum(getattr(r, field) for r in samples) / len(samples), 1)

    return [len(rows), round(statistics.median(r.measured for r in rows), 1),
            sum(r.visible for r in rows), percent(rows, "visible"), percent(rows, "multi"),
            percent(rows, "accepted"),
            *[percent([r for r in rows if r.camera == c], "visible") for c in CAMERAS]]


def reports(frames, output):
    columns = ["Frames", "Median measured magnitude deg/s", "Frames with tags", "Any tag %",
               "MultiTag solve %", "Accepted pose %", *[f"{c} any tag %" for c in CAMERAS]]
    plateaus = collections.defaultdict(list)
    for frame in frames:
        if abs(frame.target - frame.profile) < 0.1:
            plateaus[abs(frame.target)].append(frame)
    output.mkdir(exist_ok=True, parents=True)
    with (output / "turn-sweep-results.csv").open("w", encoding="utf-8", newline="") as file:
        writer = csv.writer(file, lineterminator="\n")
        writer.writerow(["Target magnitude deg/s", "Direction", *columns])
        for rate, rows in sorted(plateaus.items()):
            outbound = [r for r in rows if r.leg == 2 or r.target > 0]
            inbound = [r for r in rows if r.leg == 3 or r.target < 0]
            if outbound and inbound:
                writer.writerow([rate, "Both", *summary(rows)])
                writer.writerow([rate, "Outbound", *summary(outbound)])
                writer.writerow([rate, "Return", *summary(inbound)])
            else:
                writer.writerow([rate, "Outbound only" if outbound else "Return only", *summary(rows)])
    with (output / "measured-rate-bands.csv").open("w", encoding="utf-8", newline="") as file:
        writer = csv.writer(file, lineterminator="\n")
        writer.writerow(["From deg/s inclusive", "To deg/s exclusive", *columns])
        for low, high in zip(BANDS, BANDS[1:]):
            rows = [r for r in frames if low <= r.measured < high]
            if rows:
                writer.writerow([low, high, *summary(rows)])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("output", type=Path, help="Directory for the two CSV reports")
    args = parser.parse_args()
    reports(moving_frames(read_loops(args.log)), args.output)

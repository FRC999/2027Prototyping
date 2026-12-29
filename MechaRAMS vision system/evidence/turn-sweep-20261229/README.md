# Team 999 • December 29, 2026 turn sweep

The physical run stopped at the far end on leg 21. The [hardware result](../../CAMERA_TURN_SWEEP.md)
describes the stop and the remaining questions. This folder supports offline
review without a robot or either Orange Pi.

| File | Purpose |
|---|---|
| [Team999-turn-sweep.wpilog.gz](Team999-turn-sweep.wpilog.gz) | Selected channels from the verified recording, including command state, camera results, gyro rate, positions and finish checks. |
| [Leg 21 samples](leg-21-finish.csv) | Per-loop position, velocity, finish conditions and each accepted camera Y. Blanks mean no accepted pose in that loop. |
| [Rate bands](measured-rate-bands.csv) | Frame coverage grouped by actual yaw rate, including acceleration and deceleration. |
| [Pass results](../../CAMERA_TURN_SWEEP_20261229.csv) | Constant commanded-rate intervals, separated by direction and pooled. |

## Replay on Windows

Use the [repository setup](../../../CONTINUE.md#restore-the-tools) to install
the static camera environment, which includes robotpy-wpiutil 2026.2.2.
From the **repository root**, run the following commands. The analyzer reads
the compressed file directly. It can also read the original WPILOG.

```powershell
$python = Join-Path $env:LOCALAPPDATA 'Team999\CameraCalibration\venv\Scripts\python.exe'
$folder = 'MechaRAMS vision system\evidence\turn-sweep-20261229'
$out = Join-Path $env:TEMP 'Team999-turn-replay'
& $python .\VisionTestingAndCalibration\tools\turn-sweep\analyze.py "$folder\Team999-turn-sweep.wpilog.gz" $out
Compare-Object (Get-Content 'MechaRAMS vision system\CAMERA_TURN_SWEEP_20261229.csv') (Get-Content "$out\turn-sweep-results.csv")
Compare-Object (Get-Content "$folder\measured-rate-bands.csv") (Get-Content "$out\measured-rate-bands.csv")
```

Both comparisons should be empty. The original analysis rejected 646
camera results with invalid or widely spaced gyro brackets. It found
no skipped sequence numbers during enabled Auto. Analyze one run per
input when comparing lighting or pipeline settings.

For visual inspection, decompress the gzip copy into a separate folder
and open the resulting WPILOG in AdvantageScope. Inspect robot-relative
FPGA seconds 250.50–259.10. Plot `TurnSweep/Status`, `DriveToPose/MeasuredPose`,
`DriveToPose/TranslationErrorMeters`, `DriveToPose/FinishMotionQualifiedThisLoop`
and each `Vision/CameraN/LastAcceptedPose` alongside `AcceptedFrames`.
AdvantageKit output paths start with `/RealOutputs/`. A last pose can
remain displayed for many loops after the last acceptance.

## Provenance

The source is the 44,040,192-byte snapshot of `akit_26-12-29_21-59-18.wpilog`
from Team 999. Its SHA-256 is
`ca4a6dc94d7a1fdf2911158694c1f1d82827e3af49632c113a3c20da3797e08d`.
The compressed extract keeps the original timebase, record values, schemas
and channel IDs for 183 selected entries. Unrelated channels are omitted.
Its SHA-256 is
`7adb9747016b48b19bf9d879b64f16f611d27a42c10e69e63fae9584d163ef8d`.
The complete raw source and CTRE files remain in the laptop backup.

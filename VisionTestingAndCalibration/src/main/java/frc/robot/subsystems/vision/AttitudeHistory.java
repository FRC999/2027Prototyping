package frc.robot.subsystems.vision;

import static frc.robot.Constants.VisionConstants.*;
import java.util.Optional;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.geometry.Rotation3d;
import edu.wpi.first.math.interpolation.TimeInterpolatableBuffer;

/** Interpolate raw Pigeon orientation in FPGA time. Do not use fused CTRE yaw as a reference. */
final class AttitudeHistory {
  private final TimeInterpolatableBuffer<Rotation3d> history =
      TimeInterpolatableBuffer.createBuffer(COMPARISON_MOTION_HISTORY_SECONDS);

  void clear() { history.clear(); }

  void add(double time, Rotation3d attitude) {
    if (!Double.isFinite(time) || !Double.isFinite(attitude.getX())
        || !Double.isFinite(attitude.getY()) || !Double.isFinite(attitude.getZ())) return;
    history.addSample(time, attitude);
  }

  Optional<Rotation3d> at(double time) {
    var samples = history.getInternalBuffer();
    Double a = samples.floorKey(time), b = samples.ceilingKey(time);
    // Do not accept WPILib's endpoint clamping or interpolate through a long outage.
    if (a == null || b == null || b - a > VISION_SEED_MAX_STALENESS_SECONDS) {
      return Optional.empty();
    }
    return history.getSample(time);
  }

  /** All signed angular channels use yaw, pitch, roll order and degrees. */
  static double[] differences(Rotation3d robotFromCamera, Rotation3d gyro) {
    return new double[] {
        Math.toDegrees(MathUtil.angleModulus(robotFromCamera.getZ() - gyro.getZ())),
        Math.toDegrees(MathUtil.angleModulus(robotFromCamera.getY() - gyro.getY())),
        Math.toDegrees(MathUtil.angleModulus(robotFromCamera.getX() - gyro.getX()))
    };
  }
}

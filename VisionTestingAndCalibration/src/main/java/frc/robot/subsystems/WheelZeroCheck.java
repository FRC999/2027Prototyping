package frc.robot.subsystems;

import com.ctre.phoenix6.configs.MagnetSensorConfigs;
import com.ctre.phoenix6.signals.MagnetHealthValue;
import com.ctre.phoenix6.signals.SensorDirectionValue;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import frc.robot.Constants.SwerveConstants.ModuleConfig;
import org.littletonrobotics.junction.Logger;

/** Read-only CANcoder check. No subsystem requirement, motor request or persistent write. */
public final class WheelZeroCheck extends Command {
  private static final String UI = "Wheel Zero ";
  private static final String[] CORNERS = {"FL", "FR", "BL", "BR"};
  private final DriveSubsystem drive;
  private final ModuleConfig[] configs;
  private final WheelZero[] samples = new WheelZero[4];
  private final double[] previous = new double[4];
  private final double[] offsets = new double[4];
  private final Timer timer = new Timer();
  private int checked;
  private int retries;
  private double validUntil;

  public boolean consumeReview() {
    boolean valid = Timer.getFPGATimestamp() < validUntil;
    validUntil = 0;
    return valid;
  }
  private boolean done;

  public WheelZeroCheck(DriveSubsystem drive) {
    this.drive = drive;
    configs = drive.getModuleConfigsForDocs();
    status("IDLE - align mechanically with power off first");
  }

  @Override public boolean runsWhenDisabled() { return true; }

  @Override public void initialize() {
    checked = retries = 0;
    validUntil = 0;
    done = false;
    timer.restart();
    for (int i = 0; i < 4; i++) {
      samples[i] = new WheelZero();
      previous[i] = Double.NEGATIVE_INFINITY;
      publish(i, "ConfiguredRot", configs[i].angleOffsetRotations());
      publish(i, "ErrorDeg", Double.NaN);
      publish(i, "SuggestedRot", Double.NaN);
    }
    status("READING - hands clear");
    if (!DriverStation.isDisabled()) finish("REJECTED - disable first");
  }

  @Override public void execute() {
    if (done) return;
    if (!DriverStation.isDisabled()) { finish("ABORTED - enabled"); return; }
    if (timer.hasElapsed(5)) { finish("TIMEOUT - check CAN traffic"); return; }
    // Bound configuration traffic to one read per loop, during a requested capture only.
    if (checked < 4) {
      int i = checked;
      var encoder = drive.getModule(i).getEncoder();
      var actual = new MagnetSensorConfigs();
      if (!encoder.getConfigurator().refresh(actual, 0.010).isOK()) {
        if (++retries >= 4) finish("CAN TIMEOUT - " + CORNERS[i]);
        return;
      }
      retries = 0;
      checked++;
      if (encoder.getDeviceID() != configs[i].cancoderId()
          || actual.SensorDirection != SensorDirectionValue.CounterClockwise_Positive
          || !(Math.abs(WheelZero.wrap(actual.MagnetOffset - configs[i].angleOffsetRotations())) < .0005)) {
        finish("CHECK CAN CONFIG - " + CORNERS[i]);
        return;
      }
      offsets[i] = actual.MagnetOffset;
      return;
    }

    boolean complete = true;
    var states = drive.getState().ModuleStates;
    for (int i = 0; i < 4; i++) {
      var encoder = drive.getModule(i).getEncoder();
      var angle = encoder.getAbsolutePosition();
      var health = encoder.getMagnetHealth();
      if (!angle.getStatus().isOK() || !health.getStatus().isOK()
          || health.getValue() != MagnetHealthValue.Magnet_Green
          || !(health.getTimestamp().getLatency() < 1.0)
          || !(angle.getTimestamp().getLatency() < .10)
          || !(Math.abs(states[i].speedMetersPerSecond) < .02)) {
        finish("CHECK SENSOR OR MOTION - " + CORNERS[i]);
        return;
      }
      double stamp = angle.getTimestamp().getTime();
      if (stamp > previous[i]) {
        previous[i] = stamp;
        try {
          samples[i].add(angle.getValueAsDouble());
        } catch (IllegalArgumentException ex) {
          finish(CORNERS[i] + " - " + ex.getMessage());
          return;
        }
      }
      complete &= samples[i].ready();
    }
    if (!complete) return;
    boolean valid = true;
    for (int i = 0; i < 4; i++) {
      publish(i, "ErrorDeg", samples[i].errorDegrees());
      valid &= Double.isFinite(samples[i].suggestion(offsets[i]));
    }
    if (valid) {
      validUntil = Timer.getFPGATimestamp() + 60;
      for (int i = 0; i < 4; i++) publish(i, "SuggestedRot", samples[i].suggestion(offsets[i]));
    }
    finish(valid ? "REVIEW - no changes written" : "STOP - over 15 deg, check forward marks and IDs");
  }

  private void publish(int i, String field, double value) {
    String key = UI + CORNERS[i] + " " + field;
    SmartDashboard.putNumber(key, value);
    Logger.recordOutput(key, value);
  }

  private void status(String value) {
    SmartDashboard.putString(UI + "Status", value);
    Logger.recordOutput(UI + "Status", value);
  }

  private void finish(String value) { done = true; status(value); }
  @Override public boolean isFinished() { return done; }
  @Override public void end(boolean interrupted) {
    if (interrupted) finish("CANCELLED");
  }
}

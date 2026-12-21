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
  private final WheelConfigReader reader;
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
    reader = new WheelConfigReader(DriverStation::isDisabled, i -> {
      var encoder = drive.getModule(i).getEncoder();
      var actual = new MagnetSensorConfigs();
      // Use the Phoenix default (100 ms in 26.3.0) on this worker only.
      // The command still checks its own five-second deadline on every robot tick.
      var result = encoder.getConfigurator().refresh(actual);
      return new WheelConfigReader.Reading(encoder.getDeviceID(), result.value,
          actual.SensorDirection == SensorDirectionValue.CounterClockwise_Positive, actual.MagnetOffset);
    });
    status("IDLE - align mechanically with power off first");
  }

  @Override public boolean runsWhenDisabled() { return true; }

  @Override public void initialize() {
    checked = 0;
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
    else if (!reader.begin()) finish("BUSY - previous read still pending");
    Logger.recordOutput("WheelZero/InitMs", timer.get() * 1000);
  }

  @Override public void execute() {
    if (done) return;
    if (!DriverStation.isDisabled()) { finish("ABORTED - enabled"); return; }
    if (timer.hasElapsed(5)) { finish("TIMEOUT - check CAN traffic"); return; }
    if (checked < 4) {
      Logger.recordOutput("WheelZero/RequestedId", configs[checked].cancoderId());
      WheelConfigReader.Attempt attempt;
      try {
        attempt = reader.poll(checked);
      } catch (RuntimeException failure) {
        finish("READ FAILED - " + CORNERS[checked]);
        return;
      }
      if (attempt == null) return;
      var actual = attempt.reading();
      Logger.recordOutput("WheelZero/ConfigId", actual.id());
      Logger.recordOutput("WheelZero/ConfigAttempt", attempt.number());
      Logger.recordOutput("WheelZero/ConfigStatus", actual.status());
      Logger.recordOutput("WheelZero/ConfigReadMs", attempt.elapsedMs());
      if (attempt.retry()) return;
      if (actual.status() != 0) {
        finish("CAN TIMEOUT - " + CORNERS[checked]);
        return;
      }
      var expected = configs[checked];
      if (!actual.matches(expected.cancoderId(), expected.angleOffsetRotations())) {
        finish("CHECK CAN CONFIG - " + CORNERS[checked]);
        return;
      }
      offsets[checked] = actual.offset();
      checked++;
      if (checked == 4) Logger.recordOutput("WheelZero/RequestedId", 0);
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

  private void finish(String value) {
    reader.abandon();
    Logger.recordOutput("WheelZero/RequestedId", 0);
    done = true;
    status(value);
  }
  @Override public boolean isFinished() { return done; }
  @Override public void end(boolean interrupted) {
    if (interrupted) finish("CANCELLED");
  }
}

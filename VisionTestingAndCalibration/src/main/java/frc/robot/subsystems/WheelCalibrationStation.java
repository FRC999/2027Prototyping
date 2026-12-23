package frc.robot.subsystems;

import static frc.robot.Constants.WheelCalibrationConstants.*;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.configs.MagnetSensorConfigs;
import com.ctre.phoenix6.hardware.CANcoder;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.MagnetHealthValue;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.networktables.StringArrayPublisher;
import edu.wpi.first.networktables.StringSubscriber;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import frc.robot.subsystems.WheelCalibration.Action;
import frc.robot.subsystems.WheelCalibration.Reading;
import frc.robot.subsystems.WheelCalibration.State;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Test-only CAN reads and dashboard exchange. No CAN configuration writes or source edits. */
public final class WheelCalibrationStation {
  private final DriveSubsystem drive;
  private final Command neutral;
  private final WheelCalibration calibration = new WheelCalibration();
  private final StringArrayPublisher panel;
  private final StringSubscriber request;
  private final Reading[] readings = new Reading[4];
  private final String[] devices = new String[12];
  private final Config[] offsets = new Config[4];
  private CompletableFuture<Config[]> pending;
  private String visibleState = "";
  private String token = "";
  private boolean active;
  private double nextConfig, nextDisplay;
  private long sequence;

  private record Config(double offset, String error) {}

  public WheelCalibrationStation(DriveSubsystem drive) {
    this.drive = drive;
    neutral = drive.wheelCalibrationNeutral();
    // Separate namespace keeps automatically created SmartDashboard entries out of other modes.
    var table = NetworkTableInstance.getDefault().getTable("Team999/WheelCalibration");
    panel = table.getStringArrayTopic("Panel").publish();
    request = table.getStringTopic("Request").subscribe("");
    panel.set(new String[0]);
  }

  /** Called before the scheduler so joystick, SysId and dashboard commands cannot take the drive. */
  public void periodic() {
    if (!DriverStation.isTest()) {
      if (active) {
        CommandScheduler.getInstance().cancel(neutral);
        hide();
      }
      active = false;
      return;
    }
    active = true;
    if (!neutral.isScheduled()) CommandScheduler.getInstance().schedule(neutral);
    if (!DriverStation.isDSAttached()) {
      if (!visibleState.isEmpty()) hide();
      return;
    }

    double now = Timer.getFPGATimestamp();
    boolean disabled = DriverStation.isDisabled();
    if (disabled) refreshOffsets(now);
    else invalidateConfig();
    for (int i = 0; i < readings.length; i++) inspect(i);
    if (!disabled) {
      calibration.unavailable();
    } else {
      String click = request.get();
      Action action = Action.NONE;
      if (!token.isEmpty() && click.equals("CAPTURE:" + token) && visibleState.equals("READY")) {
        action = Action.CAPTURE;
      } else if (!token.isEmpty() && click.equals("RESET:" + token) && visibleState.equals("FROZEN")) {
        action = Action.RESET;
        invalidateConfig();
        Arrays.fill(readings, null);
      }
      calibration.update(readings, action);
    }
    String state = disabled ? calibration.state().name() : "ENABLED";
    if (!visibleState.equals(state)) {
      visibleState = state;
      // A click from a previous ready window, mode or robot boot cannot replay.
      token = UUID.randomUUID().toString();
      nextDisplay = 0;
    }
    if (now >= nextDisplay) {
      nextDisplay = now + DISPLAY_PERIOD_SECONDS;
      publish();
    }
  }

  private void hide() {
    calibration.unavailable();
    invalidateConfig();
    visibleState = token = "";
    panel.set(new String[0]);
  }

  private void invalidateConfig() {
    pending = null;
    Arrays.fill(offsets, null);
    nextConfig = 0;
  }

  // A Phoenix configuration refresh may block. Never wait for one on the scheduler thread.
  private void refreshOffsets(double now) {
    if (pending != null && pending.isDone()) {
      Config[] results = pending.getNow(null);
      System.arraycopy(results, 0, offsets, 0, offsets.length);
      pending = null;
      nextConfig = now + CONFIG_RETRY_SECONDS;
    }
    if (pending != null || now < nextConfig) return;
    for (Config config : offsets) {
      if (config == null || !config.error().isEmpty()) {
        pending = CompletableFuture.supplyAsync(this::readOffsets);
        return;
      }
    }
  }

  private Config[] readOffsets() {
    Config[] result = new Config[4];
    for (int i = 0; i < result.length; i++) {
      if (!DriverStation.isTest() || !DriverStation.isDisabled() || !DriverStation.isDSAttached()) {
        result[i] = new Config(Double.NaN, "mode changed");
        continue;
      }
      try {
        var config = new MagnetSensorConfigs();
        var status = drive.getModule(i).getEncoder().getConfigurator().refresh(config, CONFIG_TIMEOUT_SECONDS);
        result[i] = status.isOK() && Double.isFinite(config.MagnetOffset)
            ? new Config(config.MagnetOffset, "")
            : new Config(Double.NaN, "offset read " + status);
      } catch (RuntimeException ex) {
        result[i] = new Config(Double.NaN, "offset read failed");
      }
    }
    return result;
  }

  private static boolean fresh(BaseStatusSignal signal, double age) {
    return signal.getStatus().isOK() && signal.getTimestamp().getLatency() <= age;
  }

  private boolean motor(TalonFX device, int slot) {
    String id = device.getDeviceID() + " ";
    var faults = device.getFaultField();
    if (!device.isConnected() || !fresh(faults, MAX_STATUS_AGE_SECONDS)) {
      devices[slot] = id + "OFFLINE / stale";
      return false;
    }
    int bits = faults.getValue();
    devices[slot] = id + (bits == 0 ? "OK"
        : "WARN " + (device.getFault_RotorFault1().getValue() ? "RotorFault1 " : "")
            + "0x" + Integer.toHexString(bits));
    return true; // Motor fault bits are informational for this encoder-only measurement.
  }

  private void inspect(int i) {
    var module = drive.getModule(i);
    boolean driveOnline = motor(module.getDriveMotor(), 3 * i);
    boolean steerOnline = motor(module.getSteerMotor(), 3 * i + 1);
    CANcoder encoder = module.getEncoder();
    var angle = encoder.getAbsolutePosition();
    var magnet = encoder.getMagnetHealth();
    var faults = encoder.getFaultField();
    String problem = "";
    if (!encoder.isConnected() || !fresh(angle, MAX_ANGLE_AGE_SECONDS)
        || !Double.isFinite(angle.getValueAsDouble()) || !Double.isFinite(angle.getTimestamp().getTime())) {
      problem = "OFFLINE / stale angle";
      offsets[i] = null;
    } else if (!fresh(magnet, MAX_STATUS_AGE_SECONDS) || !fresh(faults, MAX_STATUS_AGE_SECONDS)) {
      problem = "stale health";
    } else if (magnet.getValue() != MagnetHealthValue.Magnet_Green) {
      problem = magnet.getValue().toString();
    } else if (faults.getValue() != 0) {
      problem = "fault 0x" + Integer.toHexString(faults.getValue());
    } else if (offsets[i] == null && DriverStation.isDisabled()) {
      problem = "waiting for offset";
    } else {
      problem = offsets[i] == null ? "" : offsets[i].error();
    }
    devices[3 * i + 2] = encoder.getDeviceID() + " " + (problem.isEmpty() ? "OK" : problem);
    readings[i] = driveOnline && steerOnline && problem.isEmpty() && offsets[i] != null
        ? new Reading(angle.getValueAsDouble(), angle.getTimestamp().getTime(), offsets[i].offset())
        : null;
  }

  // One atomic NT value per update: header, then four rows of drive, turn, encoder, offset.
  private void publish() {
    String[] data = new String[20];
    data[0] = Long.toString(++sequence);
    data[1] = token;
    data[2] = visibleState;
    data[3] = calibration.state() == State.SAMPLING ? calibration.progress() + "/" + SAMPLE_COUNT : "";
    for (int i = 0; i < readings.length; i++) {
      System.arraycopy(devices, 3 * i, data, 4 + 4 * i, 3);
      data[7 + 4 * i] = calibration.result(i);
    }
    panel.set(data);
  }
}

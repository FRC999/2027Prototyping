import com.ctre.phoenix6.signals.MagnetHealthValue;
import edu.wpi.first.networktables.NetworkTable;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import frc.robot.Constants.SwerveConstants;
import frc.robot.Robot;
import frc.robot.subsystems.DriveSubsystem;
import java.util.Arrays;

/** Standalone desktop check using the built robot JAR and Phoenix simulation. See WHEEL_CALIBRATION.md. */
public final class WheelCalibrationScreen {
  private static NetworkTable table;

  private static void tick(int cycles) throws Exception {
    for (int i = 0; i < cycles; i++) {
      DriverStationSim.notifyNewData();
      Thread.sleep(20);
    }
  }

  private static void expect(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  private static void near(double actual, double expected) {
    expect(Math.abs(actual - expected) < 1e-6, "Expected " + expected + ", got " + actual);
  }

  // Inspect the running subsystem without exposing test hooks in the deployed code.
  private static Object field(Object owner, String name) throws Exception {
    var f = owner.getClass().getDeclaredField(name);
    f.setAccessible(true);
    return f.get(owner);
  }

  private static String[] await(String state) throws Exception {
    String[] panel = {};
    for (int i = 0; i < 200; i++) {
      tick(1);
      panel = table.getEntry("Panel").getStringArray(new String[0]);
      if (state.equals(panel.length == 0 ? "hidden" : panel[2])) return panel;
    }
    throw new AssertionError("Expected " + state + ", got " + Arrays.toString(panel));
  }

  private static void check(Robot robot) throws Exception {
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setJoystickIsXbox(0, true);
    DriverStationSim.setJoystickAxisCount(0, 6);
    DriverStationSim.setJoystickButtonCount(0, 10);
    DriverStationSim.setJoystickPOVCount(0, 1);
    DriverStationSim.setJoystickPOV(0, 0, -1);
    DriverStationSim.setEnabled(false);
    tick(65);
    var drive = (DriveSubsystem) field(field(robot, "robotContainer"), "drive");
    table = NetworkTableInstance.getDefault().getTable("Team999/WheelCalibration");
    var request = table.getEntry("Request");
    await("hidden");
    for (int i = 0; i < 4; i++) {
      drive.getModule(i).getEncoder().getSimState().setMagnetHealth(MagnetHealthValue.Magnet_Green);
    }
    DriverStationSim.setTest(true);
    request.setString("CAPTURE:" + await("READY")[1]);
    await("SAMPLING");
    var rearLeft = drive.getModule(2).getEncoder().getSimState();
    rearLeft.setMagnetHealth(MagnetHealthValue.Magnet_Red);
    expect(await("WAITING")[14].contains("25 Magnet_Red"), "Expected MOD 2 magnet diagnostic");
    rearLeft.setMagnetHealth(MagnetHealthValue.Magnet_Green);
    String click = "CAPTURE:" + await("READY")[1];
    request.setString(click);
    var frozen = await("FROZEN");
    for (int i = 0; i < 4; i++) {
      expect(Double.isFinite(Double.parseDouble(frozen[7 + 4 * i])), "Missing offset");
    }

    DriverStationSim.setEnabled(true);
    DriverStationSim.setJoystickAxis(0, 1, -1.0);
    DriverStationSim.setJoystickButton(0, 3, true);
    DriverStationSim.setJoystickAxis(0, 3, 1.0);
    await("ENABLED");
    tick(25);
    expect(drive.getCurrentCommand().getName().equals("Wheel calibration neutral"), "Drive ownership");
    for (int i = 0; i < 4; i++) {
      var module = drive.getModule(i);
      near(module.getDriveMotor().getMotorVoltage().getValueAsDouble(), 0);
      near(module.getSteerMotor().getMotorVoltage().getValueAsDouble(), 0);
    }
    DriverStationSim.setJoystickButton(0, 3, false);
    DriverStationSim.setJoystickAxis(0, 1, 0);
    DriverStationSim.setJoystickAxis(0, 3, 0);
    DriverStationSim.setEnabled(false);
    DriverStationSim.setTest(false);
    await("hidden");
    tick(12);
    DriverStationSim.setTest(true);
    var again = await("FROZEN");
    for (int i = 0; i < 4; i++) {
      expect(again[7 + 4 * i].equals(frozen[7 + 4 * i]), "Frozen result changed");
    }
    request.setString("RESET:" + again[1]);
    var cleared = await("READY");
    for (int i = 0; i < 4; i++) expect(cleared[7 + 4 * i].isEmpty(), "Reset failed");
    request.setString(click);
    tick(30);
    expect(table.getEntry("Panel").getStringArray(new String[0])[2].equals("READY"), "Replayed click");
    DriverStationSim.setTest(false);
    DriverStationSim.setAutonomous(true);
    tick(10);
    await("hidden");
    DriverStationSim.setAutonomous(false);

    var req = SwerveConstants.FIELD_CENTRIC_REQUEST;
    DriverStationSim.setJoystickAxis(0, 1, -1.0);
    DriverStationSim.setEnabled(true);
    tick(20);
    near(req.VelocityX, 5.21);
    DriverStationSim.setJoystickButton(0, 6, true);
    DriverStationSim.setJoystickAxis(0, 4, -1.0);
    tick(10);
    near(req.VelocityX, 5.21 * .35);
    near(req.RotationalRate, 2 * Math.PI * .35);
    DriverStationSim.setJoystickButton(0, 6, false);
    tick(10);
    near(req.VelocityX, 5.21);
    near(req.RotationalRate, 2 * Math.PI);
    DriverStationSim.setJoystickAxis(0, 1, -.049);
    tick(10);
    near(req.VelocityX, 0);
    DriverStationSim.setEnabled(false);
    tick(10);
    System.out.println("Wheel calibration simulation PASS");
  }

  public static void main(String[] args) {
    expect(RobotBase.isSimulation(), "Desktop only");
    RobotBase.startRobot(() -> {
      Robot robot = new Robot();
      new Thread(() -> {
        try {
          check(robot);
        } catch (Throwable t) {
          t.printStackTrace();
          System.exit(1);
        } finally {
          RobotBase.suppressExitWarning(true);
          robot.endCompetition();
        }
      }).start();
      return robot;
    });
  }
}

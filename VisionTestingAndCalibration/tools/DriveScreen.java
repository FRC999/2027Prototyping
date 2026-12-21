import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import frc.robot.Robot;

/** Desktop only. Exercise the real robot lifecycle with simulated DS packets and Phoenix. */
public class DriveScreen {
  static final NetworkTableInstance nt = NetworkTableInstance.getDefault();

  static String read(String name) {
    return nt.getEntry("/SmartDashboard/" + name).getString("-");
  }

  static void tick() throws Exception {
    DriverStationSim.notifyNewData();
    Thread.sleep(20);
  }

  static void expect(String name, String prefix) throws Exception {
    for (int i = 0; i < 400; i++) {
      tick();
      if (read(name).startsWith(prefix)) return;
      if (name.equals("Drive Status") && read(name).startsWith("ABORTED")) break;
    }
    throw new AssertionError(name + " expected " + prefix + " got " + read(name)
        + " / " + read("Drive Preflight") + " / " + read("Drive Status") + " / "
        + nt.getEntry("/AdvantageKit/RealOutputs/LocalizationHealth/LastSensorFault").getString("-"));
  }

  static void hold(boolean pressed) {
    DriverStationSim.setJoystickButton(0, 5, pressed);
    DriverStationSim.setJoystickButton(0, 6, pressed);
  }

  static void select(String name) {
    nt.getEntry("/SmartDashboard/Drive Mode/selected").setString(name);
  }

  static void motorCheck(String action) throws Exception {
    DriverStationSim.setTest(true);
    for (int i = 0; i < 70; ++i) tick();
    String check = "Drive Motor Check";
    String arm = "/SmartDashboard/Drive Motor Check - Arm (Disabled Only)/running";
    nt.getEntry(arm).setBoolean(true);
    expect(check, "FAULT"); // no review
    nt.getEntry("/SmartDashboard/Wheel Zero - Capture (Disabled Only)/running").setBoolean(true);
    expect("Wheel Zero Status", "READING");
    expect("Wheel Zero Status", "REVIEW");
    expect(check, "OFF");
    nt.getEntry(arm).setBoolean(true);
    expect(check, "ARMED");
    expect("Wheel Zero Test", "OFF");
    DriverStationSim.setEnabled(true);
    expect(check, "READY");
    var output = nt.getEntry("/AdvantageKit/RealOutputs/DriveMotorCheck/RequestedVolts");
    var speeds = nt.getEntry("/AdvantageKit/RealOutputs/DriveMotorCheck/SpeedMps");
    DriverStationSim.setJoystickButton(0, 5, true);
    for (int i = 0; i < 10; i++) tick();
    if (output.getDouble(-1) != 0 || !read(check).equals("READY"))
      throw new AssertionError("one bumper");
    hold(true);
    expect(check, "DRIVING");
    for (int i = 0; i < 30; i++) tick();
    double[] values = speeds.getDoubleArray(new double[0]);
    System.out.println("PULSE " + read(check) + " V=" + output.getDouble(-1)
        + " mps=" + java.util.Arrays.toString(values));
    if (values.length != 4 || output.getDouble(-1) != .65) throw new AssertionError("pulse");
    for (double value : values) if (!(value > .03 && value < .60))
      throw new AssertionError("speed");
    if (action.equals("motor-release")) {
      DriverStationSim.setJoystickButton(0, 5, false);
      expect(check, "RELEASED");
    } else if (action.equals("motor-disable")) {
      DriverStationSim.setEnabled(false);
      expect(check, "OFF");
    } else if (action.equals("motor-unplug")) {
      DriverStationSim.setJoystickButtonCount(0, 0);
      expect(check, "FAULT");
      DriverStationSim.setJoystickButtonCount(0, 10);
    } else {
      expect(check, "TIMEOUT");
    }
    hold(true);
    for (int i = 0; i < 25; ++i) tick();
    if (output.getDouble(-1) != 0 || read(check).equals("DRIVING"))
      throw new AssertionError("restarted");
    DriverStationSim.setEnabled(false);
    hold(false);
    expect(check, "OFF");
    nt.getEntry(arm).setBoolean(true);
    expect(check, "FAULT");
    System.out.println("SCREEN PASS " + action);
  }

  static void exercise(String action) throws Exception {
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setJoystickIsXbox(0, true);
    DriverStationSim.setJoystickButtonCount(0, 10);
    DriverStationSim.setJoystickAxisCount(0, 6);
    DriverStationSim.setEnabled(false);
    DriverStationSim.setAutonomous(false);
    expect("Robot Profile", "DRIVE SIM");
    expect("Drive Selected", "DRIVER PRACTICE");
    if (action.startsWith("motor-")) {
      motorCheck(action);
      return;
    }
    boolean straight = action.equals("straight");
    if (straight) {
      select("STRAIGHT CHECK");
      expect("Drive Selected", "STRAIGHT CHECK");
    }
    try (var requests = nt.getStructTopic("/AdvantageKit/RealOutputs/Practice/RequestedRobot",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds());
         var measured = nt.getStructTopic("/AdvantageKit/RealOutputs/Drive/Speeds",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds())) {
      for (int i = 0; i < 55; i++) tick();
      DriverStationSim.setJoystickAxis(0, 1, -.5);
      expect("Drive Preflight", "CENTER_STICKS");
      DriverStationSim.setJoystickAxis(0, 1, 0);
      expect("Drive Preflight", "OK");
      nt.getEntry("/SmartDashboard/Drive - Arm (Disabled Only)/running").setBoolean(true);
      expect("Drive Status", "ARMED");
      hold(true);
      DriverStationSim.setEnabled(true);
      expect("Drive Status", "WAIT_RELEASE");
      hold(false);
      expect("Drive Status", "READY");
      hold(true);
      expect("Drive Status", "RUNNING");
      DriverStationSim.setJoystickAxis(0, 1, straight ? -1 : -.5);
      if (straight) {
        DriverStationSim.setJoystickAxis(0, 0, 1);
        DriverStationSim.setJoystickAxis(0, 4, -1);
      }
      for (int i = 0; i < 35; i++) tick();
      expect("Drive Status", "RUNNING");
      var cmd = requests.get();
      var actual = measured.get();
      System.out.println("SCREEN requested " + cmd + " simulated " + actual);
      if (!(Math.abs(cmd.vxMetersPerSecond - (straight ? .45 : .731)) < .002
          && cmd.vyMetersPerSecond == 0 && cmd.omegaRadiansPerSecond == 0
          && actual.vxMetersPerSecond > .1)) throw new AssertionError("Unexpected forward check");
      String reason = switch (action) {
        case "straight" -> {
          DriverStationSim.setJoystickAxis(0, 1, 1);
          for (int i = 0; i < 30; i++) tick();
          if (!(requests.get().vxMetersPerSecond < -.44 && measured.get().vxMetersPerSecond < -.1))
            throw new AssertionError("Reverse check");
          DriverStationSim.setJoystickButton(0, 5, false);
          yield "RELEASED";
        }
        case "switch" -> {
          select("STRAIGHT CHECK");
          yield "MODE_CHANGED";
        }
        case "unplug" -> {
          DriverStationSim.setJoystickButtonCount(0, 0);
          yield "DS_XBOX_OR_FMS";
        }
        case "disable" -> {
          DriverStationSim.setEnabled(false);
          yield "";
        }
        case "full" -> {
          DriverStationSim.setJoystickAxis(0, 1, -1);
          for (int i = 0; i < 30; i++) tick();
          expect("Drive Status", "RUNNING");
          System.out.println("SCREEN full " + requests.get() + " simulated " + measured.get());
          if (Math.abs(requests.get().vxMetersPerSecond - 5.85) > .001)
            throw new AssertionError("Full stick clipped");
          hold(false);
          yield "RELEASED";
        }
        case "practice" -> {
          DriverStationSim.setJoystickAxis(0, 1, 0);
          DriverStationSim.setJoystickAxis(0, 0, -.5);
          DriverStationSim.setJoystickAxis(0, 4, .5);
          for (int i = 0; i < 25; i++) tick();
          expect("Drive Status", "RUNNING");
          var side = requests.get();
          System.out.println("SCREEN practice " + side + " simulated " + measured.get());
          if (!(side.vyMetersPerSecond > .7 && side.omegaRadiansPerSecond < -.5
              && measured.get().vyMetersPerSecond > .1 && measured.get().omegaRadiansPerSecond < 0))
            throw new AssertionError("Strafe/turn signs");
          DriverStationSim.setJoystickButton(0, 6, false);
          yield "RELEASED";
        }
        default -> throw new IllegalArgumentException(action);
      };
      expect("Drive Status", "ABORTED / " + reason);
      DriverStationSim.setJoystickButtonCount(0, 10);
      hold(true);
      for (int i = 0; i < 25; i++) tick();
      if (!read("Drive Status").startsWith("ABORTED") || requests.get().vxMetersPerSecond != 0
          || requests.get().vyMetersPerSecond != 0 || requests.get().omegaRadiansPerSecond != 0)
        throw new AssertionError("Restarted");
      DriverStationSim.setEnabled(false);
      tick();
      System.out.println("SCREEN PASS " + action + " " + read("Drive Status"));
    }
  }

  public static void main(String[] args) {
    RobotBase.startRobot(() -> {
      if (!RobotBase.isSimulation()) throw new IllegalStateException("Desktop only");
      var robot = new Robot();
      new Thread(() -> {
        try { exercise(args[0]); }
        catch (Throwable ex) { ex.printStackTrace(); System.exit(1); }
        finally { RobotBase.suppressExitWarning(true); robot.endCompetition(); }
      }).start();
      return robot;
    });
  }
}

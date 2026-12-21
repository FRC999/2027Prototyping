import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import frc.robot.Robot;
import org.photonvision.targeting.PhotonPipelineResult;
import org.photonvision.targeting.PhotonTrackedTarget;
import org.photonvision.targeting.MultiTargetPNPResult;
import org.photonvision.targeting.PnpResult;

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
      if (name.equals("Drive Status") && read(name).startsWith("ABORTED") && i > 4) break;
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

  static void floorCheck(String action) throws Exception {
    String[] modes = {"FLOOR 1 - 0.25 m/s", "FLOOR 2 - 0.50 m/s",
        "FLOOR 3 - 0.75 m/s", "FLOOR 4 - 2.00 m/s", "FLOOR 5 - 4.00 m/s"};
    double[] peaks = {.25, .5, .75, 2, 4};
    for (int i = 0; i < 65; i++) tick();
    select(modes[4]);
    expect("Drive Preflight", "VERIFY_2MPS_STOP_FIRST");
    select(modes[3]);
    expect("Drive Preflight", "COMPLETE_HIGH_FIRST");
    select(modes[1]);
    expect("Drive Preflight", "RELEASE_LOW_FIRST");
    try (var requests = nt.getStructTopic("/AdvantageKit/RealOutputs/Practice/RequestedRobot",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds());
         var measured = nt.getStructTopic("/AdvantageKit/RealOutputs/Drive/Speeds",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds())) {
      for (int run = 0; run < modes.length; run++) {
        select(modes[run]);
        expect("Drive Selected", modes[run]);
        if (run == 4) {
          expect("Drive Preflight", "CONFIRM_10M_CLEAR");
          nt.getEntry("/SmartDashboard/Floor 5 - Confirm 10 m clear (Disabled Only)/running").setBoolean(true);
        }
        if (run == 3) {
          expect("Drive Preflight", "CONFIRM_7M_CLEAR");
          nt.getEntry("/SmartDashboard/Floor 4 - Confirm 7 m clear (Disabled Only)/running").setBoolean(true);
        }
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
        // Sample the actual plateau. Host sleep duration varies, especially during JVM startup.
        for (int i = 0; i < 32; i++) tick();
        for (int i = 0; i < 30 && requests.get().vxMetersPerSecond < peaks[run] - .001; i++) tick();
        var cmd = requests.get();
        var act = measured.get();
        System.out.println("FLOOR " + run + " " + read("Drive Status") + " cmd " + cmd + " sim " + act);
        if (Math.abs(cmd.vxMetersPerSecond - peaks[run]) > .001 || cmd.vyMetersPerSecond != 0
            || cmd.omegaRadiansPerSecond != 0 || !(act.vxMetersPerSecond > peaks[run] * .5))
          throw new AssertionError("speed " + read("Drive Preflight"));
        if (run == 0) {
          if (action.equals("floor-change")) select(modes[1]);
          else if (action.equals("floor-stick")) DriverStationSim.setJoystickAxis(0, 1, -.5);
          else if (action.equals("floor-stale")) Thread.sleep(180);
          else DriverStationSim.setJoystickButton(0, 6, false);
          expect("Drive Status", switch (action) {
            case "floor-change" -> "ABORTED / MODE_CHANGED";
            case "floor-stick" -> "ABORTED / CENTER_STICKS";
            case "floor-stale" -> "ABORTED / DS_STALE";
            default -> "ABORTED / RELEASED";
          });
        } else expect("Drive Status", "COMPLETE");
        System.out.println("STOP " + read("Drive Status"));
        hold(true);
        for (int i = 0; i < 25; i++) tick();
        if (requests.get().vxMetersPerSecond != 0 || Math.abs(measured.get().vxMetersPerSecond) > .03
            || read("Drive Status").startsWith("RUNNING")) throw new AssertionError("stop");
        hold(false);
        DriverStationSim.setEnabled(false);
        for (int i = 0; i < 15; ++i) tick();
        if (!action.equals("floor")) break;
      }
      if (action.equals("floor")) expect("Drive Preflight", "VERIFY_2MPS_STOP_FIRST");
    }
    System.out.println("SCREEN PASS " + action);
  }

  static void mockCamera() throws Exception {
    String path = "/photonvision/front-left/";
    var serde = PhotonPipelineResult.photonStruct;
    try (var pub = nt.getRawTopic(path + "rawBytes").publish(serde.getTypeString());
         var heartbeat = nt.getIntegerTopic(path + "heartbeat").publish()) {
      var transform = new edu.wpi.first.math.geometry.Transform3d(
          2, 3, .5, new edu.wpi.first.math.geometry.Rotation3d());
      var solution = new MultiTargetPNPResult(new PnpResult(transform, .2),
          java.util.List.of((short) 21, (short) 24));
      var corner = new org.photonvision.targeting.TargetCorner(2, 3);
      var corners = java.util.List.of(corner, corner, corner, corner);
      var targets = java.util.stream.Stream.of(21, 24).map(id -> new PhotonTrackedTarget(
          0, 0, 0, 0, id, -1, 0, transform, transform, .1, corners, corners)).toList();
      for (int i = 0; i < 210; i++) {
        long time = edu.wpi.first.wpilibj.RobotController.getFPGATime();
        var result = new PhotonPipelineResult(i, time, time, 0,
            targets, java.util.Optional.of(solution));
        var packet = new org.photonvision.common.dataflow.structures.Packet(1024);
        serde.pack(packet, result);
        pub.set(packet.getWrittenDataCopy());
        heartbeat.set(i);
        tick();
      }
    }
  }

  static void reposition(String action) throws Exception {
    select("REPOSITION");
    expect("Drive Selected", "REPOSITION 2.00 m/s");
    try (var cmd = nt.getStructTopic("/AdvantageKit/RealOutputs/Practice/RequestedRobot",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds());
         var speed = nt.getStructTopic("/AdvantageKit/RealOutputs/Drive/Speeds",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds())) {
      for (int i = 0; i < 65; i++) tick();
      DriverStationSim.setJoystickAxis(0, 1, -.5);
      expect("Drive Preflight", "CENTER_STICKS");
      DriverStationSim.setEnabled(true);
      expect("Drive Status", "ABORTED");
      DriverStationSim.setJoystickAxis(0, 1, 0);
      for (int i = 0; i < 12; ++i) tick();
      if (!read("Drive Status").startsWith("ABORTED")) throw new AssertionError("auto resume");
      DriverStationSim.setEnabled(false);
      DriverStationSim.setJoystickAxis(0, 0, .031496);
      DriverStationSim.setJoystickAxis(0, 4, .03937);
      expect("Drive Status", "DISABLED / READY");
      DriverStationSim.setEnabled(true);
      expect("Drive Status", "RUNNING");
      for (int i = 0; i < 10; ++i) tick();
      if (speed.get().vxMetersPerSecond != 0 || cmd.get().vyMetersPerSecond != 0
          || cmd.get().omegaRadiansPerSecond != 0) throw new AssertionError("centered motion");
      DriverStationSim.setJoystickAxis(0, 0, 0);
      DriverStationSim.setJoystickAxis(0, 4, 0);
      DriverStationSim.setJoystickAxis(0, 1, -.5);
      for (int i = 0; i < 10; ++i) tick();
      if (Math.abs(cmd.get().vxMetersPerSecond - .25) > .001) throw new AssertionError("cube");
      DriverStationSim.setJoystickAxis(0, 1, -1);
      for (int i = 0; i < 58; ++i) tick();
      System.out.println("MOVE " + cmd.get() + " sim " + speed.get());
      expect("Drive Status", "RUNNING");
      if (cmd.get().vxMetersPerSecond != 2 || !(speed.get().vxMetersPerSecond > 1.5))
        throw new AssertionError("translation");
      if (action.equals("move-capture") || action.equals("move-empty")) {
        DriverStationSim.setJoystickButton(0, 1, true);
        expect("Capture Status", "SETTLING");
        for (int i = 0; i < 8; i++) tick();
        if (cmd.get().vxMetersPerSecond != 0) throw new AssertionError("A failed to stop");
        DriverStationSim.setJoystickAxis(0, 1, 0);
        if (action.equals("move-capture")) {
          mockCamera();
          expect("Capture Status", "RECORDED");
          System.out.println("MOVE counts " + read("Capture Counts"));
          if (!read("Capture Counts").startsWith("front-left=100 ")) throw new AssertionError("count");
        } else expect("Capture Status", "NO MULTITAG");
        DriverStationSim.setJoystickAxis(0, 1, -1);
        DriverStationSim.setJoystickButton(0, 1, false);
        for (int i = 0; i < 12; i++) tick();
        if (cmd.get().vxMetersPerSecond != 0) throw new AssertionError("restart");
        DriverStationSim.setJoystickAxis(0, 1, 0);
        expect("Drive Status", "RUNNING / STICKS");
        DriverStationSim.setJoystickAxis(0, 1, -1);
        for (int i = 0; i < 12; i++) tick();
        if (cmd.get().vxMetersPerSecond != 2) throw new AssertionError("resume");
        nt.getEntry("/SmartDashboard/Drive - Cancel/running").setBoolean(true);
        expect("Drive Status", "ABORTED / CANCEL");
      } else if (action.equals("move-stale")) {
        Thread.sleep(180);
        // The independent CAN deadline and packet-age check both expire at 80 ms.
        // Either thread can report the loss first. Both must stay neutral on recovery.
        expect("Drive Status", "ABORTED / ");
        String reason = read("Drive Status");
        if (!reason.equals("ABORTED / DS_STALE") && !reason.equals("ABORTED / OUTPUT_WATCHDOG"))
          throw new AssertionError(reason);
        System.out.println("MOVE packet loss " + reason);
      } else if (action.equals("move-unplug")) {
        DriverStationSim.setJoystickButtonCount(0, 0);
        expect("Drive Status", "ABORTED / DS_XBOX_OR_FMS");
        DriverStationSim.setJoystickButtonCount(0, 10);
      } else {
        DriverStationSim.setJoystickAxis(0, 1, 0);
        for (int i = 0; i < 18; ++i) tick();
        if (Math.abs(speed.get().vxMetersPerSecond) > .03) throw new AssertionError("center stop");
        DriverStationSim.setJoystickAxis(0, 0, -1);
        DriverStationSim.setJoystickAxis(0, 4, 1);
        // Wait for the bounded quarter-turn and then the wheel speed ramp.
        for (int i = 0; i < 100; ++i) {
          tick();
          if (speed.get().vyMetersPerSecond > 1.2 && speed.get().omegaRadiansPerSecond < -.25) break;
        }
        System.out.println("TURN " + cmd.get() + " sim " + speed.get());
        expect("Drive Status", "RUNNING");
        if (!(speed.get().vyMetersPerSecond > .12 && speed.get().omegaRadiansPerSecond < -.2))
          throw new AssertionError("left and clockwise");
        select("DRIVER PRACTICE");
        expect("Drive Status", "ABORTED / MODE_CHANGED");
        select("REPOSITION");
      }
      for (int i = 0; i < 25; ++i) tick();
      if (!read("Drive Status").startsWith("ABORTED") || cmd.get().vxMetersPerSecond != 0
          || Math.hypot(speed.get().vxMetersPerSecond, speed.get().vyMetersPerSecond) > .03)
        throw new AssertionError("restarted");
      DriverStationSim.setEnabled(false);
      tick();
      System.out.println("SCREEN PASS " + action + " " + read("Drive Status"));
    }
  }

  static void normalTeleop() throws Exception {
    expect("Drive Selected", "TELEOP 2.00 m/s");
    expect("Drive Status", "DISABLED / READY");
    try (var cmd = nt.getStructTopic("/AdvantageKit/RealOutputs/Practice/RequestedRobot",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds());
         var measured = nt.getStructTopic("/AdvantageKit/RealOutputs/Drive/Speeds",
            ChassisSpeeds.struct).subscribe(new ChassisSpeeds())) {
      DriverStationSim.setEnabled(true);
      expect("Drive Status", "RUNNING / STICKS");
      DriverStationSim.setJoystickAxis(0, 1, -.5);
      for (int i = 0; i < 20; i++) tick();
      if (Math.abs(cmd.get().vxMetersPerSecond - .25) > .001
          || !(measured.get().vxMetersPerSecond > .12)) throw new AssertionError("forward");
      // A and dashboard choices cannot interrupt normal Teleop.
      DriverStationSim.setJoystickButton(0, 1, true);
      select("FLOOR 1 - 0.25 m/s");
      DriverStationSim.setJoystickAxis(0, 1, -1);
      for (int i = 0; i < 26; i++) tick();
      System.out.println("MOVE " + cmd.get() + " sim " + measured.get() + " " + read("Drive Status"));
      if (cmd.get().vxMetersPerSecond != 2 || measured.get().vxMetersPerSecond < 1.5
          || !read("Capture Status").equals("IDLE")) throw new AssertionError("full");
      DriverStationSim.setJoystickButton(0, 1, false);
      DriverStationSim.setJoystickAxis(0, 1, 0);
      for (int i = 0; i < 28; i++) tick();
      DriverStationSim.setJoystickAxis(0, 0, -.65);
      DriverStationSim.setJoystickAxis(0, 4, .7);
      for (int i = 0; i < 38; i++) tick();
      System.out.println("TURN " + cmd.get() + " sim " + measured.get() + " " + read("Drive Status"));
      if (!(measured.get().vyMetersPerSecond > .2 && measured.get().omegaRadiansPerSecond < -.1))
        throw new AssertionError("strafe + turn " + read("Drive Preflight"));
      DriverStationSim.setJoystickButtonCount(0, 0);
      expect("Drive Status", "STOPPED / DS_XBOX_OR_FMS");
      DriverStationSim.setJoystickButtonCount(0, 10);
      for (int i = 0; i < 25; i++) tick();
      if (cmd.get().vyMetersPerSecond != 0 || Math.abs(measured.get().vyMetersPerSecond) > .03)
        throw new AssertionError("restart");
      DriverStationSim.setEnabled(false);
      DriverStationSim.setJoystickAxis(0, 0, 0);
      DriverStationSim.setJoystickAxis(0, 4, 0);
      expect("Drive Status", "DISABLED / READY");
      DriverStationSim.setJoystickButton(0, 1, true);
      expect("Capture Status", "SETTLING");
      DriverStationSim.setJoystickButton(0, 1, false);
      expect("Capture Status", "NO MULTITAG");
      System.out.println("SCREEN PASS manual");
    }
  }

  static void exercise(String action) throws Exception {
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setJoystickIsXbox(0, true);
    DriverStationSim.setJoystickButtonCount(0, 10);
    DriverStationSim.setJoystickAxisCount(0, 6);
    DriverStationSim.setEnabled(false);
    DriverStationSim.setAutonomous(false);
    expect("Robot Profile", "DRIVE SIM");
    if (action.equals("manual")) {
      normalTeleop();
      return;
    }
    expect("Drive Selected", "DRIVER PRACTICE");
    if (action.startsWith("move")) {
      reposition(action);
      return;
    }
    if (action.startsWith("floor")) {
      floorCheck(action);
      return;
    }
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
    if (args[0].equals("manual")) System.setProperty("frc999.manualSim", "true");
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

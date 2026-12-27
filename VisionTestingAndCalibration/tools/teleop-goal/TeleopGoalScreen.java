import com.ctre.phoenix6.swerve.SwerveRequest;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.networktables.NetworkTable;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import frc.robot.Constants.AutoConstants;
import frc.robot.Robot;
import frc.robot.subsystems.DriveSubsystem;

/** Desktop only. Run with the built JAR and release natives. No physical robot required. */
public final class TeleopGoalScreen {
  private static NetworkTable table;
  private static DriveSubsystem drive;
  private static SwerveRequest.RobotCentric velocity;

  private static Object field(Object owner, String name) throws Exception {
    var f = owner.getClass().getDeclaredField(name);
    f.setAccessible(true);
    return f.get(owner);
  }

  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  private static void tick(int count) throws Exception {
    for (int i = 0; i < count; i++) {
      DriverStationSim.notifyNewData();
      Thread.sleep(20);
    }
  }

  private static String[] panel() {
    return table.getEntry("Panel").getStringArray(new String[0]);
  }

  private static String[] await(String expected) throws Exception {
    for (int i = 0; i < 150; i++) {
      tick(1);
      String[] data = panel();
      if (expected.equals(data.length == 0 ? "hidden" : data[3])) return data;
    }
    throw new AssertionError(expected + " / " + java.util.Arrays.toString(panel()));
  }

  private static void send(String payload) {
    table.getEntry("Request").setString(panel()[1] + ":" + payload);
  }

  private static void run(Robot robot) throws Exception {
    table = NetworkTableInstance.getDefault().getTable(AutoConstants.TELEOP_GOAL_TABLE);
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setJoystickIsXbox(0, true);
    DriverStationSim.setJoystickAxisCount(0, 6);
    DriverStationSim.setJoystickButtonCount(0, 10);
    DriverStationSim.setJoystickPOVCount(0, 1);
    DriverStationSim.setEnabled(false);
    DriverStationSim.setTest(true);
    tick(45);
    await("hidden");
    DriverStationSim.setTest(false);
    DriverStationSim.setAutonomous(true);
    tick(12);
    await("hidden");
    DriverStationSim.setAutonomous(false);
    check(await("Disabled  /  Ready")[1].isEmpty(), "Disabled must not permit a move");
    table.getEntry("Request").setString(":4,2,90,100");
    DriverStationSim.setEnabled(true);
    String[] start = await("Ready");
    check(start[4].equals("idle"), "A disabled request must not start on enable");
    drive = (DriveSubsystem) field(field(robot, "robotContainer"), "drive");
    velocity = (SwerveRequest.RobotCentric) field(drive, "precisionRobotCentric");
    drive.resetPose(new Pose2d(3.65, 3.15, Rotation2d.kZero));
    tick(15);
    send("4,2,90,0");
    await("Speed 0% / stationary");
    send("NaN,2,90,50");
    await("Check X, Y, yaw and speed");
    send("4.25,3.45,90,10");
    var motion = await("Moving");
    double peak = 0, turn = 0;
    for (int i = 0; i < 18; i++) {
      tick(1);
      peak = Math.max(peak, Math.hypot(velocity.VelocityX, velocity.VelocityY));
      turn = Math.max(turn, Math.abs(velocity.RotationalRate));
    }
    check(peak > 0 && peak <= 0.521001, "Translation cap " + peak);
    check(turn > 0 && turn <= Math.toRadians(36.001), "Yaw cap " + turn);
    System.out.println("10% peak " + peak + " m/s, " + Math.toDegrees(turn) + " deg/s");
    send("cancel");
    await("Cancelled");
    table.getEntry("Request").setString(start[1] + ":4,2,90,100");
    tick(15);
    check(panel()[4].equals("idle"), "Old ticket replay");
    send("3.8,3.3,0,25");
    await("Moving");
    DriverStationSim.setJoystickAxis(0, 1, -.2);
    await("Manual control");
    DriverStationSim.setJoystickAxis(0, 1, 0);
    tick(15);
    send("4,3,45,25");
    await("Moving");
    DriverStationSim.setEnabled(false);
    await("Disabled  /  Disabled");
    table.getEntry("Request").setString(motion[1] + ":4,3,45,25");
    DriverStationSim.setEnabled(true);
    tick(15);
    check(panel()[4].equals("idle"), "No restart on enable");
    drive.resetPose(new Pose2d(3.65, 3.15, Rotation2d.kZero));
    tick(20);
    send("4.05,3.35,15,25");
    await("Moving");
    for (int i = 0; i < 300 && panel()[4].equals("moving"); i++) tick(1);
    System.out.println("Final pose and error " + java.util.Arrays.toString(panel()));
    check(panel()[3].equals("Settled"), "Nonzero goal did not settle");
    DriverStationSim.setEnabled(false);
    DriverStationSim.setTest(true);
    await("hidden");
    System.out.println("Teleop goal simulation PASS");
  }

  public static void main(String[] args) {
    check(RobotBase.isSimulation(), "Desktop only");
    RobotBase.startRobot(() -> {
      Robot robot = new Robot();
      new Thread(() -> {
        try {
          run(robot);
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

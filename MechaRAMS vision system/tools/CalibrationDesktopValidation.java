import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import edu.wpi.first.hal.AllianceStationID;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.networktables.StructSubscriber;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import frc.robot.Robot;

/** Desktop-only driver for the real Robot lifecycle, CTRE sim and PV sim.
 * Run as a separate JVM with the built robot jar and desktop native libraries.
 * It refuses a real HAL; sends no packets to a hardware Driver Station/roboRIO.
 * This is NOT an ideal kinematic substitute, GUI inspection or optical truth test.
 */
public final class CalibrationDesktopValidation {
  private static final NetworkTableInstance nt = NetworkTableInstance.getDefault();
  private static final String OUT = "/AdvantageKit/RealOutputs/";
  private static final AtomicReference<Robot> robot = new AtomicReference<>();
  private static StructSubscriber<Pose2d> pose;

  private static boolean bool(String key) { return nt.getEntry(OUT + key).getBoolean(false); }
  private static void tick() throws InterruptedException {
    DriverStationSim.notifyNewData();
    Thread.sleep(20);
  }
  private static void waitFor(BooleanSupplier condition, double timeout, String description)
      throws InterruptedException {
    long deadline = System.nanoTime() + (long)(timeout * 1e9);
    while (!condition.getAsBoolean()) {
      if (System.nanoTime() > deadline) throw new IllegalStateException("TIMEOUT: " + description);
      tick();
    }
  }
  private static void pause(double seconds) throws InterruptedException {
    long deadline = System.nanoTime() + (long)(seconds * 1e9);
    while (System.nanoTime() < deadline) tick();
  }
  private static void mode(boolean enabled, boolean autonomous) {
    DriverStationSim.setAutonomous(autonomous);
    DriverStationSim.setTest(false);
    DriverStationSim.setEnabled(enabled);
  }
  private static void press(String command) throws InterruptedException {
    nt.getEntry("/SmartDashboard/" + command + "/running").setBoolean(true);
    pause(.25);
  }

  private static String ui(String key) {
    return nt.getEntry("/SmartDashboard/" + key).getString("MISSING");
  }

  private static void capture(int slot, int heading) throws Exception {
    nt.getEntry("/SmartDashboard/Survey Camera").setDouble(slot);
    nt.getEntry("/SmartDashboard/Survey Heading deg").setDouble(heading);
    press("Survey - Capture (Disabled Only)");
    waitFor(() -> ui("Survey Status").startsWith("REVIEW "
        + frc.robot.Constants.VisionConstants.CAMERA_NAMES[slot]), 17, "camera survey " + slot);
    if (nt.getEntry("/SmartDashboard/Survey Samples").getDouble(0) != 100)
      throw new IllegalStateException("Incomplete sample set");
    System.out.println(ui("Survey Status") + " samples=100");
  }

  /** Default drive profile, disabled throughout. Each request must produce a fresh review. */
  private static void checkWheels() throws Exception {
    for (int run = 1; run <= 2; run++) {
      long start = System.nanoTime();
      nt.getEntry("/SmartDashboard/Wheel Zero - Capture (Disabled Only)/running").setBoolean(true);
      waitFor(() -> ui("Wheel Zero Status").startsWith("READING"), 2, "wheel capture start");
      waitFor(() -> !ui("Wheel Zero Status").startsWith("READING"), 6, "wheel capture end");
      System.out.println("CAPTURE " + run + " " + ui("Wheel Zero Status") + " after "
          + (System.nanoTime() - start) / 1e6 + " ms, Test " + ui("Wheel Zero Test"));
      if (!ui("Wheel Zero Status").startsWith("REVIEW")
          || !ui("Wheel Zero Test").equals("OFF") || bool("Drive/ManualDriveAllowed")) {
        throw new IllegalStateException("Disabled capture failed");
      }
      pause(.3);
    }
  }

  private static void check() throws Exception {
    for (int i = 0; i < 4; i++) {
      int slot = i;
      waitFor(() -> bool("Vision/Camera" + slot + "/Connected"), 10, "camera " + i);
    }
    System.out.println("ALL FOUR CONNECTED " + ui("Survey Field"));
    mode(true, false);
    pause(.3);
    DriverStationSim.setJoystickButton(0, 1, true);
    pause(.15);
    DriverStationSim.setJoystickButton(0, 1, false);
    mode(false, false);
    pause(1);
    System.out.println("POSE " + pose.get());
    nt.getEntry("/SmartDashboard/Survey Robot X m").setDouble(1.5);
    nt.getEntry("/SmartDashboard/Survey Robot Y m").setDouble(2);
    capture(0, 0);
    capture(1, 0);
    DriverStationSim.setTest(true);
    pause(.3);
    press("Wheel Zero - Arm Test (Disabled Only)");
    if (!ui("Wheel Zero Test").equals("FAULT")) throw new AssertionError("Armed without capture");
    press("Wheel Zero - Capture (Disabled Only)");
    waitFor(() -> !ui("Wheel Zero Status").startsWith("READING"), 6, "wheel capture");
    System.out.println("WHEELS " + ui("Wheel Zero Status"));
    if (!ui("Wheel Zero Status").startsWith("REVIEW")) throw new IllegalStateException("wheel read");
    DriverStationSim.setTest(true);
    pause(.3);
    press("Wheel Zero - Arm Test (Disabled Only)");
    System.out.println("ARM " + ui("Wheel Zero Test"));
    DriverStationSim.setEnabled(true);
    pause(.4);
    System.out.println("ENABLED " + ui("Wheel Zero Test"));
    DriverStationSim.setJoystickButton(0, 5, true);
    DriverStationSim.setJoystickButton(0, 6, true);
    pause(.4);
    System.out.println("HOLD " + ui("Wheel Zero Test"));
    DriverStationSim.setJoystickButton(0, 5, false);
    pause(.2);
    System.out.println("RELEASE " + ui("Wheel Zero Test"));
    if (!ui("Wheel Zero Test").equals("RELEASED")) throw new IllegalStateException("release");
    DriverStationSim.setJoystickButton(0, 5, true);
    pause(.2);
    if (!ui("Wheel Zero Test").equals("RELEASED")) throw new IllegalStateException("rearmed");
    mode(false, false);
    pause(.4);
    System.out.println("DISABLED " + ui("Wheel Zero Test"));
    DriverStationSim.setJoystickButton(0, 5, false);
    DriverStationSim.setJoystickButton(0, 6, false);
    mode(true, false);
    pause(.3);
    DriverStationSim.setJoystickAxis(0, 4, -.27);
    waitFor(() -> Math.abs(pose.get().getRotation().getDegrees()) > 173, 9, "rotate in sim");
    DriverStationSim.setJoystickAxis(0, 4, 0);
    pause(.7);
    mode(false, false);
    pause(.8);
    System.out.println("REAR POSE " + pose.get());
    capture(2, 180);
    capture(3, 180);
    System.out.println("CALIBRATION SCREEN COMPLETE");
  }
  public static void main(String[] args) throws Exception {
    if (!RobotBase.isSimulation()) throw new IllegalStateException("Desktop HAL required");
    RobotBase.suppressExitWarning(true);
    Thread runtime = new Thread(() -> RobotBase.startRobot(() -> {
      Robot r = new Robot(); robot.set(r); return r;
    }), "real-robot-desktop-runtime");
    runtime.setDaemon(true);
    runtime.start();
    int exitCode = 0;
    try {
      pose = nt.getStructTopic(OUT + "Drive/Pose", Pose2d.struct).subscribe(new Pose2d());
      long deadline = System.nanoTime() + 20_000_000_000L;
      while (robot.get() == null) {
        if (System.nanoTime() > deadline) throw new IllegalStateException("Robot startup failed");
        Thread.sleep(20);
      }
      DriverStationSim.setDsAttached(true);
      DriverStationSim.setAllianceStationId(AllianceStationID.Blue1);
      DriverStationSim.setJoystickIsXbox(0, true);
      DriverStationSim.setJoystickAxisCount(0, 6);
      DriverStationSim.setJoystickButtonCount(0, 10);
      DriverStationSim.setJoystickPOVCount(0, 1);
      DriverStationSim.setJoystickPOV(0, 0, -1);
      mode(false, false);
      pause(1);
      if (args.length == 1 && args[0].equals("--wheels-only")) checkWheels();
      else if (args.length == 0) check();
      else throw new IllegalArgumentException("Expected --wheels-only or no arguments");
    } catch (Throwable ex) {
      System.err.println("SURVEY " + ui("Survey Status"));
      exitCode = 1;
      ex.printStackTrace();
    } finally {
      mode(false, false);
      pause(.3);
      if (robot.get() != null) robot.get().endCompetition();
      runtime.join(2000);
    }
    System.exit(exitCode);
  }
}

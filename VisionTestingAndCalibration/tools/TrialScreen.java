import edu.wpi.first.wpilibj.*;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import edu.wpi.first.networktables.*;
import frc.robot.Robot;

/** Desktop harness only. Never included in the robot artifact. */
public class TrialScreen {
  static NetworkTableInstance nt = NetworkTableInstance.getDefault();
  static NetworkTableEntry key(String name) { return nt.getEntry("/SmartDashboard/"+name); }
  static String get(String name) { return key(name).getString("-"); }
  static String previous = "";
  static void tick() throws Exception {
    DriverStationSim.notifyNewData();
    Thread.sleep(20);
    String text = get("Trial Preflight")+" | "+get("Trial Status")+" | "+get("Localization Health");
    String fault = nt.getEntry("/AdvantageKit/RealOutputs/LocalizationHealth/SensorFault").getString("");
    if (!fault.isEmpty()) text += " | " + fault;
    if (!text.equals(previous)) {
      System.out.println("SCREEN "+text);
      previous=text;
    }
  }
  static void waitFor(String name,String expected,int count) throws Exception {
    for (int i=0; i<count; i++) {
      tick();
      if (get(name).startsWith(expected)) return;
      if (get("Trial Status").startsWith("ABORTED")) {
        System.out.println("SCREEN unexpected stop: " + previous);
        break;
      }
    }
    for (var t : nt.getTopics()) {
      if (t.getName().matches(".*/(GyroAge|OdometryAge|OdometryValid|GyroYawRateSignalOK|MultiAgeSeconds|SeparationMeters|SeparationDeg|State|Reason)$"))
        System.out.println("SCREEN "+t.getName()+" = "+nt.getEntry(t.getName()).getValue().getValue());
    }
    throw new AssertionError(name+" did not reach "+expected);
  }
  static void press(String name) throws Exception {
    key("Trial - "+name+" (Disabled Only)/running").setBoolean(true);
    for (int i=0;i<5;i++) tick();
  }
  static void run(String route,String action) throws Exception {
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setJoystickIsXbox(0,true);
    DriverStationSim.setJoystickButtonCount(0,10);
    DriverStationSim.setJoystickAxisCount(0,6);
    DriverStationSim.setAutonomous(false);
    DriverStationSim.setEnabled(false);
    waitFor("Robot Profile","TRIAL SIM",600);
    key("Trial Route/selected").setString(route);
    for (int i=0;i<70;i++) tick();
    press("Reference");
    if (action.equals("blocked")) {
      waitFor("Trial Preflight","BLOCKED_PATH",100);
      String name = get("Trial Blocker");
      if (!name.startsWith("Leg ")) throw new AssertionError("Missing blocker: " + name);
      press("Arm");
      waitFor("Trial Status","ABORTED / BLOCKED_PATH",90);
      System.out.println("SCREEN PASS blocked " + name);
      return;
    }
    waitFor("Trial Preflight","OK",450);
    press("Arm");
    waitFor("Trial Status","ARMED",90);
    DriverStationSim.setJoystickButton(0,5,true);
    DriverStationSim.setJoystickButton(0,6,true);
    DriverStationSim.setEnabled(true);
    waitFor("Trial Status","WAIT_RELEASE",90);
    DriverStationSim.setJoystickButton(0,5,false);
    DriverStationSim.setJoystickButton(0,6,false);
    waitFor("Trial Status","READY",90);
    DriverStationSim.setJoystickButton(0,5,true);
    DriverStationSim.setJoystickButton(0,6,true);
    waitFor("Trial Status","RUNNING",90);
    if (action.equals("gap")) key("SIM Hide Tags").setBoolean(true);
    if (action.equals("release")) DriverStationSim.setJoystickButton(0,5,false);
    if (action.equals("disable")) DriverStationSim.setEnabled(false);
    if (action.equals("unplug")) DriverStationSim.setJoystickButtonCount(0,0);
    waitFor("Trial Status", switch(action) {
      case "gap" -> "ABORTED / MULTITAG_GAP";
      case "release" -> "ABORTED / RELEASED";
      case "disable" -> "ABORTED";
      case "unplug" -> "ABORTED / DS_XBOX_OR_FMS";
      case "finish" -> "COMPLETE";
      default -> throw new IllegalArgumentException(action);
    },1000);
    DriverStationSim.setJoystickButtonCount(0,10);
    key("SIM Hide Tags").setBoolean(false);
    DriverStationSim.setJoystickButton(0,5,true);
    for(int i=0;i<30;i++) {
      tick();
      if(get("Trial Status").startsWith("RUNNING")) throw new AssertionError("restarted");
    }
    DriverStationSim.setEnabled(false);
    for (int i=0;i<15;i++) tick();
    System.out.println("SCREEN PASS "+route+" "+action);
  }
  public static void main(String[] args) {
    System.setProperty("frc999.trialSim", "true");
    RobotBase.startRobot(() -> {
      var robot = new Robot();
      new Thread(() -> {
        try { run(args[0],args[1]); }
        catch(Throwable ex) { ex.printStackTrace(); System.exit(1); }
        finally {
          RobotBase.suppressExitWarning(true);
          robot.endCompetition();
        }
      }).start();
      return robot;
    });
  }
}

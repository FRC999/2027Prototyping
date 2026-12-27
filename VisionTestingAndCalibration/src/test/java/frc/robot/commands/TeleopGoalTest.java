package frc.robot.commands;

import static org.junit.jupiter.api.Assertions.*;

import frc.robot.Constants.AutoConstants;
import org.junit.jupiter.api.Test;

class TeleopGoalTest {
  @Test
  void fieldCoordinatesAndSpeedUseRobotLimits() {
    var goal = TeleopGoal.parse("3.25,2.75,-90,25");
    assertEquals(3.25, goal.pose().getX());
    assertEquals(2.75, goal.pose().getY());
    assertEquals(-90, goal.pose().getRotation().getDegrees(), 1e-9);
    assertEquals(AutoConstants.TELEOP_GOAL_MAX_SPEED_METERS_PER_SECOND / 4,
        goal.speedMetersPerSecond());
    assertEquals(Math.PI / 2, goal.omegaRadiansPerSecond(), 1e-12);
    assertEquals(0, TeleopGoal.parse("0,0,90,0").omegaRadiansPerSecond());
    assertEquals(2 * Math.PI, TeleopGoal.parse("1,2,180,100").omegaRadiansPerSecond(), 1e-12);
    assertEquals(0, TeleopGoal.parse("0,0,0,0").speedMetersPerSecond());
    assertEquals(AutoConstants.TELEOP_GOAL_MAX_SPEED_METERS_PER_SECOND,
        TeleopGoal.parse("7.5,5,180,100").speedMetersPerSecond());
  }

  @Test
  void rejectInvalidOrIncompleteRequests() {
    for (String request : new String[]{"1,2,3", "1,2,,4", "1,2,3,4,5", "NaN,2,0,1",
        "1,Infinity,0,1", "1,2,NaN,1", "-1,2,0,1", "8,2,0,1", "1,-1,0,1",
        "1,6,0,1", "1,2,0,-1", "1,2,0,101", "1,2,0,2.5"}) {
      assertThrows(IllegalArgumentException.class, () -> TeleopGoal.parse(request));
    }
  }
}

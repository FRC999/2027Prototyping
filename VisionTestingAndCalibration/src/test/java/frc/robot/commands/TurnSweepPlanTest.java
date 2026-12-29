package frc.robot.commands;

import static frc.robot.Constants.TurnSweepConstants.*;
import static org.junit.jupiter.api.Assertions.*;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.trajectory.TrapezoidProfile;
import edu.wpi.first.math.trajectory.TrapezoidProfile.State;
import frc.robot.Constants.AutoConstants;
import org.junit.jupiter.api.Test;

class TurnSweepPlanTest {
  @Test
  void checksStartAndSegmentIncludingPivots() {
    assertTrue(TurnSweepPlan.atStart(TurnSweepPlan.START));
    assertTrue(TurnSweepPlan.atStart(new Pose2d(1.07, 1.16, Rotation2d.fromDegrees(-28.8))));
    assertFalse(TurnSweepPlan.atStart(Pose2d.kZero));
    assertFalse(TurnSweepPlan.atStart(new Pose2d(START_X, START_Y, Rotation2d.kZero)));
    var a = TurnSweepPlan.legs().get(0).target();
    var b = TurnSweepPlan.legs().get(1).target();
    assertTrue(TurnSweepPlan.insideLane(a, b, a.interpolate(b, 0.5)));
    assertTrue(TurnSweepPlan.insideLane(b, b, b));
    assertFalse(TurnSweepPlan.insideLane(a, b, new Pose2d(6, LANE_Y, Rotation2d.kZero)));
    assertFalse(TurnSweepPlan.insideLane(a, b, new Pose2d(3, 3.1, Rotation2d.kZero)));
    assertFalse(TurnSweepPlan.insideLane(a, b, new Pose2d(Double.NaN, 2, Rotation2d.kZero)));
    assertThrows(IllegalArgumentException.class,
        () -> new TurnSweepPlan.Motion(a, TurnSweepPlan.legs().get(0)));
    assertThrows(IllegalArgumentException.class,
        () -> new TurnSweepPlan.Motion(a, new TurnSweepPlan.Leg("bad", b, 361, 0)));
  }

  @Test
  void simulateEveryPassBothWaysIncludingFullSpeedWraps() {
    var legs = TurnSweepPlan.legs();
    assertEquals(31, legs.size());
    var from = TurnSweepPlan.START;
    int passes = 0;
    double nominal = START_PAUSE_S;
    for (var leg : legs) {
      var target = leg.target();
      var linear = new TrapezoidProfile(new TrapezoidProfile.Constraints(
          SPEED_MPS, AutoConstants.PRECISION_MAX_ACCEL_METERS_PER_SECOND_SQUARED));
      var end = new State(target.getTranslation().getDistance(from.getTranslation()), 0);
      linear.calculate(0, new State(), end);
      nominal += linear.totalTime() + PAUSE_S;
      if (leg.signedDps() != 0) {
        var m = new TurnSweepPlan.Motion(from, leg);
        assertEquals((passes % 2 == 0 ? 1 : -1) * PASSES.get(passes / 2).degreesPerSecond(),
            leg.signedDps(), 1e-8);
        passes++;
        assertTrue(m.delay > 0);
        assertFalse(m.finished(m.delay));
        assertTrue(m.finished(m.driveTime));
        assertEquals(linear.totalTime(), m.driveTime, 1e-8);
        assertEquals(leg.signedDps(), Math.toDegrees(m.sample(m.driveTime / 2).velocity), 1e-7);
        double initial = from.getRotation().getRadians();
        var last = m.sample(0);
        double cruise = 0;
        for (double t = 0; t <= m.driveTime; t += AutoConstants.PRECISION_PROFILE_PERIOD_SECONDS) {
          var yaw = m.sample(t);
          assertTrue(Math.abs(yaw.velocity) <= Math.toRadians(Math.abs(leg.signedDps())) + 1e-7);
          assertTrue(Math.abs(yaw.velocity - last.velocity) <=
              AutoConstants.PRECISION_MAX_ANGULAR_ACCEL_RAD_PER_SECOND_SQUARED * 0.02 + 1e-7);
          var drive = linear.calculate(t, new State(), end);
          if (Math.abs(Math.toDegrees(yaw.velocity) - leg.signedDps()) < 1e-5) {
            cruise += 0.02;
            assertEquals(SPEED_MPS, drive.velocity, 1e-7);
          }
          assertTrue(Math.abs(yaw.velocity) * Math.hypot(0.567, 0.565) / 2 + drive.velocity
              < AutoConstants.TELEOP_GOAL_MAX_SPEED_METERS_PER_SECOND);
          last = yaw;
        }
        assertTrue(cruise >= 0.38);
        if (Math.abs(leg.signedDps()) == 360) assertTrue(cruise >= 1);
        var finalYaw = m.sample(m.driveTime);
        assertEquals(0, finalYaw.velocity, 1e-8);
        assertEquals(Math.copySign(60, leg.signedDps()) + 360 * leg.signedTurns(),
            Math.toDegrees(finalYaw.position - initial), 1e-6);
        assertEquals(0, new Rotation2d(finalYaw.position).minus(target.getRotation()).getRadians(),
            1e-8);
      }
      from = target;
    }
    assertEquals(26, passes);
    assertEquals(legs.get(0).target(), from);
    assertTrue(nominal > 145 && nominal < 160);
  }
}

package frc.robot.trial;

import static org.junit.jupiter.api.Assertions.*;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import frc.robot.trial.LocalizationHealth.State;
import frc.robot.trial.TrialCourse.Route;
import frc.robot.trial.TrialGuard.Phase;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrialTest {
  private final TrialGuard g = new TrialGuard();
  private final TrialCourse c = new TrialCourse(
      new Pose2d(2.5, 2, Rotation2d.kZero), .6, 15, .45, .7, 35, 90, .65, .25, .12, 5,
      List.of(new TrialCourse.Box(5.9,.5,6.1,3.5,"Fixture")));
  private final LocalizationHealth h = new LocalizationHealth(4, TrialSettings.SIM_LIMITS);

  @Test void repositionNeedsCleanEnableAndCannotRecoverInPlace() {
    g.startReposition(false, "");
    assertFalse(g.tickReposition(true, ""));
    var off = new TrialGuard();
    off.startReposition(true, "CENTER_STICKS");
    assertFalse(off.tickReposition(true, ""));
    for (boolean enabled : new boolean[]{false, true}) {
      var fresh = new TrialGuard();
      fresh.startReposition(true, "");
      assertTrue(fresh.tickReposition(true, ""));
      assertFalse(fresh.tickReposition(enabled, enabled ? "SENSOR_FAULT" : ""));
      assertFalse(fresh.tickReposition(true, ""));
    }
  }

  @Test void mustReleaseThenHoldOnce() {
    g.arm(1, true, true, "");
    assertEquals(31, g.deadline());
    assertFalse(g.tick(2,true,false,false,false,""));
    assertFalse(g.tick(3,true,true,true,true,""));
    assertEquals(Phase.WAIT_RELEASE, g.phase());
    assertFalse(g.tick(4,true,true,false,false,""));
    assertEquals(Phase.READY, g.phase());
    assertFalse(g.tick(5,true,true,false,true,""));
    assertTrue(g.tick(6,true,true,true,true,""));
    assertTrue(g.tick(7,true,true,true,true,""));
    assertFalse(g.tick(8,true,true,true,false,""));
    assertEquals("RELEASED", g.reason());
    assertFalse(g.tick(9,true,true,true,true,""));
    g.finish();
    assertEquals(Phase.ABORTED, g.phase());
  }

  @Test void faultsAndExpiryLatch() {
    g.arm(1,false,true,"");
    assertEquals(Phase.ABORTED,g.phase());
    g.arm(1,true,true,"DS");
    assertEquals("DS",g.reason());
    g.arm(1,true,true,"");
    assertFalse(g.tick(31,true,false,false,false,""));
    for (int i = 0; i < 5; i++) {
      g.arm(1,true,true,"");
      assertFalse(g.tick(2,true,true,false,false,""));
      assertTrue(g.tick(3,true,true,true,true,""));
      if (i == 4) g.finish();
      assertFalse(g.tick(i == 0 ? 23 : 4,i != 1,i != 2,true,true,i == 3 ? "GAP" : ""));
      assertEquals(i == 4 ? Phase.COMPLETE : Phase.ABORTED,g.phase());
      if (i == 3) assertEquals("GAP",g.reason());
    }
  }

  private LocalizationHealth.Report check(double t) {
    return h.evaluate(t,true,true,0,0,0);
  }

  @Test void silenceAndRecoveryCountDistinctMultiUpdates() {
    assertNull(h.fix(0));
    assertEquals(State.DEGRADED,check(1).state());
    for (int i=1;i<=3;i++) {
      h.accepted(0,i*.05+1,2,c.start(),c.start());
      assertEquals(i,check(i*.05+1).streak());
      assertEquals(i,check(i*.05+1).streak());
    }
    assertEquals(State.HEALTHY,check(1.16).state());
    assertEquals(State.DEGRADED,h.evaluate(1.3,true,true,2,0,0).state());
    assertEquals(State.DEGRADED,check(1.7).state());
    h.accepted(1,1.7,1,c.start(),c.start());
    assertEquals(State.DEGRADED,check(1.71).state());
    assertEquals(State.STOP,check(1.6).state());
    h.clear();
    assertEquals(State.DEGRADED,check(2).state());
  }

  @Test void invalidHistorySensorAndLimitChecks() {
    var p = new Pose2d(0,0,Rotation2d.fromDegrees(179));
    var q = new Pose2d(.1,.1,Rotation2d.fromDegrees(-179));
    h.accepted(1,2,2,q,p);
    assertEquals(2,h.fix(1).yaw(),1e-6);
    assertEquals(State.RECOVERING,check(2).state());
    h.accepted(0,2,2,p,null);
    assertEquals(State.STOP,check(2).state());
    h.accepted(0,2,1,c.start(),p);
    assertEquals(State.STOP,check(2).state());
    assertEquals(State.DEGRADED,h.evaluate(2,true,false,0,0,0).state());
    assertEquals(State.STOP,h.evaluate(2,true,true,0,1,0).state());
    assertEquals(State.STOP,h.evaluate(2,false,true,0,0,0).state());
    assertEquals(State.UNCONFIGURED,
        new LocalizationHealth(4,null).evaluate(1,true,true,0,0,0).state());
    assertFalse(new LocalizationHealth.Limits(1,2,Double.NaN,5,6).valid());
    assertFalse(new LocalizationHealth.Limits(0,2,1,5,6).valid());
  }

  @Test void allRoutesRespectFieldAndObstacles() {
    for (var r : Route.values()) {
      assertEquals(r != Route.NONE,c.approved(r,8,4));
      assertFalse(c.approved(r,2,2));
    }
    assertTrue(c.atStart(c.start()));
    Pose2d end = c.targets(Route.FORWARD).get(0);
    assertFalse(c.atStart(end));
    assertTrue(c.inCorridor(c.start(),end,end));
    assertFalse(c.inCorridor(c.start(),c.start(),end));
    assertFalse(c.inCorridor(c.start(),end,c.targets(Route.LEFT).get(0)));
    var box = new TrialCourse.Box(2.7,1.8,2.8,2.2,"Example");
    assertTrue(box.intersects(c.start(),end,0));
    assertTrue(box.intersects(end,c.start(),0));
    assertFalse(box.intersects(c.start(),c.start(),0));
    assertFalse(new TrialCourse.Box(2.7,2.2,2.8,2.3,"Example").intersects(c.start(),end,0));
    assertTrue(new TrialCourse.Box(2.7,2.2,2.8,2.3,"Example").intersects(c.start(),end,.21));
    assertFalse(new TrialCourse.Box(2,1,1,3,"Example").valid());
    var rotated = new TrialCourse(new Pose2d(2,2,Rotation2d.fromDegrees(90)),
        .6,15,.5,.5,35,90,.65,.25,.1,5,List.of(box));
    assertEquals(2.6,rotated.targets(Route.FORWARD).get(0).getY(),1e-8);
    assertFalse(rotated.approved(Route.FORWARD,8,4));
    assertFalse(c.approved(Route.FORWARD,Double.NaN,4));
    assertFalse(new TrialCourse(c.start(),1,15,2,1,45,45,1,.1,.1,5,List.of(box)).valid());
  }
}

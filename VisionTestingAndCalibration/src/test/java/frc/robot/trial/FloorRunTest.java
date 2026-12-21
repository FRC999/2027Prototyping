package frc.robot.trial;

import static frc.robot.trial.DriverControls.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FloorRunTest {
  @Test void shortRampedProfilesAreForwardOnly() {
    for (var mode : new DriverControls.Mode[] {FLOOR_LOW, FLOOR_MID, FLOOR_HIGH}) {
      assertTrue(mode.floor());
      assertFalse(mode.label.isEmpty());
      assertEquals(0, FloorRun.demand(mode, Double.NaN));
      assertEquals(0, FloorRun.demand(mode, -.01));
      assertEquals(0, FloorRun.demand(mode, 2));
      assertEquals(mode.speed * .5, FloorRun.demand(mode, .2), 1e-8);
      assertEquals(mode.speed, FloorRun.demand(mode, 1), 1e-8);
      assertEquals(mode.speed * .5, FloorRun.demand(mode, 1.8), 1e-8);
      double meters = 0;
      for (int i = 0; i < 200; i++) meters += .01 * FloorRun.demand(mode, i * .01);
      assertEquals(mode.speed * 1.6, meters, 1e-8);
      assertEquals(0, DriverControls.XBOX.request(mode, new DriverControls.Sticks(-1, 1, 1), 1)
          .vxMetersPerSecond);
    }
    assertFalse(PRACTICE.floor());
    assertEquals(.25, FLOOR_LOW.speed);
    assertEquals(.50, FLOOR_MID.speed);
    assertEquals(.75, FLOOR_HIGH.speed);
    assertEquals(2, FLOOR_FAST.speed);
    assertEquals(1, FloorRun.demand(FLOOR_FAST, .4));
    assertEquals(2, FloorRun.demand(FLOOR_FAST, 1));
    assertEquals(1, FloorRun.demand(FLOOR_FAST, 1.6), 1e-8);
    assertEquals("WHEEL_TRAVEL", FloorRun.wheelFault(FLOOR_FAST, 0, 1, 2.51));
  }

  @Test void speedProgressionRequiresObservedTravelAndRelease() {
    var f = new FloorRun();
    assertEquals("", f.permission(FLOOR_LOW));
    f.record(FLOOR_LOW, "RELEASED", .2, .01);
    f.record(FLOOR_LOW, "RELEASED", 1, Double.NaN);
    f.record(FLOOR_LOW, "VERIFY_PHYSICAL_STOP", 2, .4);
    f.record(FLOOR_LOW, "RELEASED", 2.01, .4);
    f.record(FLOOR_MID, "RELEASED", 1, .4);
    assertEquals("RELEASE_LOW_FIRST", f.permission(FLOOR_MID));
    f.record(FLOOR_LOW, "RELEASED", .8, .1);
    assertEquals("", f.permission(FLOOR_MID));
    f.record(FLOOR_MID, "RELEASED", .8, .3);
    f.record(FLOOR_MID, "OUTPUT_WATCHDOG", 1.5, .4);
    assertEquals("RUN_MID_FIRST", f.permission(FLOOR_HIGH));
    f.record(FLOOR_MID, "VERIFY_PHYSICAL_STOP", 2.01, .8);
    assertEquals("", f.permission(FLOOR_HIGH));
    f.record(FLOOR_HIGH, "RELEASED", 1.8, 1);
    assertEquals("COMPLETE_HIGH_FIRST", f.permission(FLOOR_FAST));
    f.record(FLOOR_HIGH, "VERIFY_PHYSICAL_STOP", 2.01, 1);
    assertEquals("", f.permission(FLOOR_FAST));
    assertNotEquals("", new FloorRun().permission(FLOOR_HIGH));
  }

  @Test void boundsAndNonfiniteSignalsFailClosed() {
    assertEquals("", FloorRun.wheelFault(FLOOR_LOW, 1, .25, .3));
    assertEquals("CHECK_ALIGNMENT", FloorRun.wheelFault(FLOOR_LOW, 6, .25, .3));
    assertEquals("WHEEL_SPEED", FloorRun.wheelFault(FLOOR_LOW, 1, -.1, .1));
    assertEquals("WHEEL_SPEED", FloorRun.wheelFault(FLOOR_LOW, 1, .5, .1));
    assertEquals("WHEEL_TRAVEL", FloorRun.wheelFault(FLOOR_LOW, 1, 0, .51));
    assertEquals("WHEEL_TRAVEL", FloorRun.wheelFault(FLOOR_LOW, 1, 0, Double.NaN));
    assertEquals("", FloorRun.motionFault(1, 2, .01, .02));
    assertEquals("DS_STALE", FloorRun.motionFault(1, 2, 0, .08));
    assertEquals("DS_STALE", FloorRun.motionFault(1, 2, 0, Double.NaN));
    assertEquals("YAW", FloorRun.motionFault(-6, 2, 0, 0));
    assertEquals("YAW", FloorRun.motionFault(0, 31, 0, 0));
    assertEquals("STRAFE", FloorRun.motionFault(0, 0, -.13, 0));
  }

  @Test void sprintRequiresRealTravelCleanHeadingAndMeasuredStopEveryTime() {
    assertEquals(4, FloorRun.demand(FLOOR_SPRINT, 1));
    assertEquals(2, FloorRun.demand(FLOOR_SPRINT, .45));
    for (int scenario = 0; scenario < 10; scenario++) {
      var f = new FloorRun();
      f.begin(FLOOR_FAST);
      f.observe(scenario == 1 ? 3 : 0, scenario == 2 ? .08 : .02, scenario == 3 ? 1 : 1.93);
      f.finishFast(2, scenario == 4 ? "RELEASED" : "VERIFY_PHYSICAL_STOP", 2.27,
          scenario == 5 ? 2.44 : 2.31);
      f.observeStop(2.08, true, .04, .01, 1);
      f.observeStop(scenario == 6 ? 2.7 : 2.32, scenario != 7,
          scenario == 8 ? .2 : .001, scenario == 9 ? .2 : .02, 1);
      assertEquals(scenario == 0, f.permission(FLOOR_SPRINT).isEmpty());
      f.begin(FLOOR_SPRINT);
      assertFalse(f.permission(FLOOR_SPRINT).isEmpty());
    }
  }
}

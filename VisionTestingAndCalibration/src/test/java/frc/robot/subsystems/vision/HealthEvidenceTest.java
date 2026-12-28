package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;
import static frc.robot.subsystems.vision.HealthEvidence.Level.*;
import org.junit.jupiter.api.Test;

class HealthEvidenceTest {
  @Test void warningUnreliableSevereAndInspectionUseCaptureTime() {
    var e = HealthEvidence.position();
    for (int i = 0; i < 20; i++) e.add(i * .025, .100);
    assertEquals(OK, e.level());
    e.add(.50, .100);
    assertEquals(WARNING, e.level());
    for (int i = 21; i <= 40; i++) e.add(i * .025, .100);
    assertEquals(UNRELIABLE, e.level());
    for (int i = 41; i <= 120; i++) e.add(i * .025, .100);
    assertEquals(INSPECT, e.level());
    e.reset();
    for (int i = 0; i <= 4; i++) e.add(i / 16.0, .200);
    assertEquals(SEVERE, e.level());
  }

  @Test void independentSignedAngularDiscrepanciesDoNotAccumulateAcrossAxes() {
    var yaw = HealthEvidence.angle();
    var pitch = HealthEvidence.angle();
    for (int i = 0; i <= 30; i++) {
      yaw.add(i / 10.0, -3.0);
      pitch.add(i / 10.0, i % 2 == 0 ? 4 : 1);
      if (i == 9) assertEquals(OK, yaw.level());
      if (i == 10) assertEquals(WARNING, yaw.level());
    }
    assertEquals(INSPECT, yaw.level());
    assertEquals(OK, pitch.level());
    for (int i = 31; i <= 42; i++) yaw.add(i / 10.0, -2.9);
    assertEquals(OK, yaw.level());
  }

  @Test void aSpikeGapsDuplicatesAndTooFewFramesCannotTriggerAnAlarm() {
    var e = HealthEvidence.position();
    e.add(0, .4);
    for (int i = 0; i <= 10; i++) e.add(0, .4);
    e.add(.25, .4);
    e.add(Double.NaN, .4);
    e.add(.26, Double.NaN);
    assertEquals(2, e.windows[2].count());
    assertEquals(OK, e.level());
    e.add(5, .4);
    assertEquals(1, e.windows[2].count());
    for (int i = 1; i <= 50; i++) e.add(5 + i * .05, .02);
    assertEquals(OK, e.level());
    assertEquals(0, e.windows[2].fraction());
    assertEquals(0, e.windows[2].span());
  }

  @Test void eightyPercentOfFiveExposuresThenOneSecondOfActualRecovery() {
    var e = HealthEvidence.position();
    for (int i = 0; i <= 4; i++) e.add(i / 16.0, i == 2 ? .01 : .22);
    assertEquals(SEVERE, e.level());
    assertEquals(.8, e.windows[2].fraction(), 1e-10);
    e.expire(1);
    assertEquals(SEVERE, e.level());
    assertEquals(0, e.recoverySeconds());
    for (int i = 0; i <= 8; i++) e.add(1 + i / 8.0, .049);
    assertEquals(9, e.recoveryCount());
    assertEquals(SEVERE, e.level());
    e.add(2.1, .049);
    assertEquals(OK, e.level());
    e.reset();
    for (int i = 0; i <= 4; i++) e.add(i / 16.0, i % 2 == 0 ? .22 : .01);
    assertEquals(OK, e.level());
  }
}

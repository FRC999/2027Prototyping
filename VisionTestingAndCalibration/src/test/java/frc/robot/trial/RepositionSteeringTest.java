package frc.robot.trial;

import static org.junit.jupiter.api.Assertions.*;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.kinematics.SwerveModuleState;
import org.junit.jupiter.api.Test;

class RepositionSteeringTest {
  @Test void steeringIsBoundedAndTranslationWaits() {
    var actual = new SwerveModuleState[]{new SwerveModuleState(), new SwerveModuleState()};
    var targets = new SwerveModuleState[]{new SwerveModuleState(.0001, Rotation2d.kCCW_90deg),
        new SwerveModuleState()};
    assertFalse(RepositionSteering.shape(targets, actual));
    assertEquals(0, targets[0].angle.getDegrees());
    targets[0] = new SwerveModuleState(.1, Rotation2d.fromDegrees(-46));
    targets[1] = new SwerveModuleState(.5, Rotation2d.kZero);
    assertTrue(RepositionSteering.shape(targets, actual));
    assertEquals(-6, targets[0].angle.getDegrees(), .001);
    assertEquals(0, targets[1].speedMetersPerSecond);
    targets[0] = new SwerveModuleState(.5, Rotation2d.fromDegrees(-175));
    assertTrue(RepositionSteering.shape(targets, actual));
    assertEquals(5, targets[0].angle.getDegrees(), .001);
    assertEquals(-.5, targets[0].speedMetersPerSecond);
  }

  @Test void rampUpButNeverDelayStops() {
    var ramp = new RepositionSteering();
    var targets = new SwerveModuleState[]{new SwerveModuleState(2, Rotation2d.kZero)};
    ramp.ramp(targets, 0);
    assertEquals(.04, targets[0].speedMetersPerSecond, 1e-9);
    for (int i = 1; i <= 50; i++) {
      targets[0].speedMetersPerSecond = 2;
      ramp.ramp(targets, i * .02);
    }
    assertEquals(2, targets[0].speedMetersPerSecond, 1e-9);
    targets[0].speedMetersPerSecond = 0;
    ramp.ramp(targets, 1.02);
    assertEquals(0, targets[0].speedMetersPerSecond);
    ramp.resetSpeed();
    targets[0].speedMetersPerSecond = -2;
    ramp.ramp(targets, 3);
    assertEquals(-.04, targets[0].speedMetersPerSecond, 1e-9);
  }

  @Test void manualDriveReportsCurrentLimitAndStopsOnOtherFlags() {
    assertTrue(RepositionSteering.manualMotorClear(0));
    assertTrue(RepositionSteering.manualMotorClear(512));
    assertFalse(RepositionSteering.manualMotorClear(512 | 33554432));
    assertFalse(RepositionSteering.manualMotorClear(33554432));
    assertFalse(RepositionSteering.manualMotorClear(1));
  }

  @Test void onlyConfirmedTransientStatorLimiting() {
    var gate = new RepositionSteering();
    assertFalse(gate.clear(33554432, true, 1));
    assertFalse(gate.clear(33554432 | 512, true, 1));
    assertFalse(gate.clear(512, false, 1));
    assertTrue(gate.clear(512, true, 1));
    assertTrue(gate.clear(512, true, 1.234));
    assertFalse(gate.clear(512, true, 1.25));
    assertTrue(gate.clear(0, false, 1.3));
    assertTrue(gate.clear(512, true, 2));
  }
}

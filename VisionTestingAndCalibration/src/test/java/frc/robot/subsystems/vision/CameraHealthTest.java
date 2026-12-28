package frc.robot.subsystems.vision;

import static frc.robot.subsystems.vision.CameraHealth.Status.*;
import static frc.robot.subsystems.vision.HealthEvidence.Level.*;
import static org.junit.jupiter.api.Assertions.*;
import frc.robot.Constants.VisionConstants.Health.Baseline;
import org.junit.jupiter.api.Test;

class CameraHealthTest {
  @Test void insufficientOrSplitPeersNeverVoteAndRawAnglesRemainAvailable() {
    var h = new CameraHealth(null);
    for (int i = 0; i <= 40; i++) {
      double t = i / 10.;
      h.update(t, true, true, t, .4, .051, true, new double[]{0,-4,0});
    }
    assertEquals(NO_CONSENSUS, h.xyStatus);
    assertEquals(OK, h.position.level());
    assertEquals(INSPECT, h.axes[1].level());
    assertEquals(OK, h.axes[0].level());
    assertEquals(-4, h.degrees[1]);
    h.update(4.1, true, true, 4.1, .5, Double.NaN, false, null);
    assertEquals(NEED_PEERS, h.xyStatus);
    assertEquals(NO_MULTITAG, h.angleStatus);
    assertFalse(h.angleVote);
    assertFalse(h.xyVote);
  }

  @Test void baselineWrapsAndMissingGyroDoesNotDisablePositionEvidence() {
    var h = new CameraHealth(new Baseline(179, -2, 0));
    h.update(0, true, true, 0, .31, .05, true, new double[]{-179,-1,-1});
    assertArrayEquals(new double[]{2,1,-1}, h.degrees, 1e-8);
    assertTrue(h.xyVote && h.angleVote);
    for (int i = 1; i <= 5; i++) {
      double t = i / 16.;
      h.update(t, true, true, t, .31, .05, true, null);
    }
    assertEquals(SEVERE, h.position.level());
    assertEquals(NO_IMU, h.angleStatus);
    assertTrue(Double.isNaN(h.degrees[0]));
    h.update(.4, true, true, .4, .01, .01, true, new double[]{1,Double.NaN,0});
    assertEquals(INVALID, h.angleStatus);
  }

  @Test void cachedFramesDoNotVoteAndLostSignalIsNotRecovery() {
    var h = new CameraHealth(null);
    h.update(1, true, true, 1, .4, .01, false, null);
    for (int i=0; i<10; i++) h.update(1.1, true, true, 1, .4, .01, false, null);
    assertEquals(1, h.position.windows[2].count());
    h.update(1.15, true, true, Double.NaN, .4, .20, false, null);
    assertEquals(NO_CONSENSUS, h.xyStatus);
    assertEquals(1, h.position.windows[2].count());
    assertFalse(h.xyVote);
    h.update(1.4, true, true, Double.NaN, .4, .01, false, null);
    assertEquals(NO_DATA, h.xyStatus);
    h.update(1.5, false, false, Double.NaN, .4, .01, false, null);
    assertEquals(OFFLINE, h.xyStatus);
    h.reset();
    assertEquals(NO_DATA, h.angleStatus);
  }
}

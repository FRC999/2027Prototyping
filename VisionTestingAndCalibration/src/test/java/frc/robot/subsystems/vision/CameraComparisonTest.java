package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import frc.robot.subsystems.vision.CameraComparison.Frame;
import org.junit.jupiter.api.Test;

class CameraComparisonTest {
  private final CameraComparison check = new CameraComparison(4);
  private final boolean[] visible = {true, true, true, true};
  private void run(double now, Frame... frames) {
    check.update(now, frames, visible);
  }
  private static Frame at(double x) { return new Frame(1, x, 2, .06); }

  @Test void equalTrustDoesNotShrinkSigmaAndOneCameraCannotDominateItsOwnPeers() {
    run(1, at(3), at(3), at(3), at(3.4));
    assertEquals(3.1, check.combined.x(), 1e-10);
    assertEquals(.06, check.combined.sigma(), 1e-10);
    assertEquals(4, check.combined.count());
    assertEquals(3, check.separatedCamera());
    assertArrayEquals(new double[] {0, 0, 0, .4}, check.deviations, 1e-10);
    assertEquals(0, check.referenceSpread());
    assertEquals(0, check.nearestPeerPair(3));
    assertEquals(3.4, check.newFrame(3).x());
    check.reset();
    run(1, at(3.4), at(3), at(3), at(3));
    assertEquals(3.1, check.combined.x(), 1e-10);
    assertEquals(0, check.separatedCamera());
    assertArrayEquals(new double[] {.4, 0, 0, 0}, check.deviations, 1e-10);
    check.reset();
    run(1, at(3), at(3), at(4), at(4));
    assertEquals(-1, check.separatedCamera());
    assertArrayEquals(new double[] {.5, .5, .5, .5}, check.deviations, 1e-10);
    assertEquals(1, check.referenceSpread());
  }

  @Test void sharedReferenceUsesBothAxesWithoutTrustWeightingAndClearsWhenPeersDisappear() {
    run(1, new Frame(1, 2.97, 1.96, .01), null, new Frame(1, 3.03, 2.04, .1),
        new Frame(1, 3.3, 2.4, .02));
    assertEquals(3, check.separatedCamera());
    assertArrayEquals(new double[] {.05, Double.NaN, .05, .5}, check.deviations, 1e-10);
    assertEquals(.10, check.nearestPeerPair(3), 1e-10);
    assertEquals(.45, check.nearestPeerPair(0), 1e-10);
    visible[3] = false;
    run(1.01, null, null, null, null);
    assertEquals(-1, check.separatedCamera());
    assertArrayEquals(new double[] {.10, Double.NaN, .10, Double.NaN}, check.deviations, 1e-10);
    run(1.5, null, null, null, null);
    for (double gap : check.deviations) assertTrue(Double.isNaN(gap));
  }

  @Test void motionIsAlignedToNewestCaptureAndOptionBUsesNormalizedInverseVariance() {
    check.addMotion(.9, Pose2d.kZero);
    check.addMotion(1.1, new Pose2d(.4, -.2, Rotation2d.kZero));
    run(1.1, at(3), new Frame(1.1, 3.7, 1.9, .12), null, null);
    assertEquals(1.1, check.combined.time());
    assertEquals(3.2, check.batch[0].x(), 1e-9);
    assertEquals(3.3, check.combined.x(), 1e-9);
    assertEquals(1.9, check.combined.y(), 1e-9);
    assertEquals(.072, check.combined.sigma(), 1e-9);
    assertEquals(.5, check.deviations[1], 1e-9);
    assertEquals(-1, check.separatedCamera());
  }

  @Test void comparisonSpansLoopsWithoutReusingOldMeasurementsInTheBatch() {
    check.addMotion(1, Pose2d.kZero);
    run(1, at(3), null, null, null);
    check.addMotion(1.02, new Pose2d(.02, 0, Rotation2d.kZero));
    run(1.02, at(3), new Frame(1.02, 3.02, 2, .06), null, null);
    assertEquals(1, check.combined.count());
    assertNull(check.batch[0]);
    assertEquals(2, check.peerCount);
    assertTrue(Double.isNaN(check.referenceSpread()));
    assertTrue(Double.isNaN(check.nearestPeerPair(0)));
    assertEquals(0, check.deviations[1], 1e-10);
    visible[0] = false;
    run(1.04, new Frame(.99, 9, 2, .06), null, null, null);
    assertEquals(0, check.combined.count());
    assertEquals(1, check.peerCount);
    assertTrue(Double.isNaN(check.deviations[1]));
    run(1.4, null, null, null, null);
    assertEquals(0, check.peerCount);
    assertTrue(Double.isNaN(check.combined.x()));
  }

  @Test void fieldHeadingRotatesMotionAndAHighTrustOutlierStillRemainsInOptionB() {
    check.addMotion(1, Pose2d.kZero);
    check.addMotion(1.1, new Pose2d(.1, 0, Rotation2d.kZero));
    check.setFieldRotation(Rotation2d.fromDegrees(90));
    run(1.1, at(3), new Frame(1.1, 3, 2.1, .06), null, new Frame(1.1, 3.4, 2.1, .03));
    assertEquals(2.1, check.batch[0].y(), 1e-10);
    assertEquals(3, check.separatedCamera());
    assertEquals(.4, check.deviations[3], 1e-10);
    assertEquals(3 + 1.6 / 6, check.combined.x(), 1e-10);
    assertEquals(.04, check.combined.sigma(), 1e-10);
  }

  @Test void missingHistoryInvalidDataAndResetCannotCreateFalseGaps() {
    check.addMotion(Double.NaN, Pose2d.kZero);
    run(1.1, at(3), new Frame(1.1, 3.7, 1.9, .12), new Frame(1, 0, 0, 0), at(Double.NaN));
    assertEquals(1, check.combined.count());
    assertEquals(1, check.peerCount);
    check.reset();
    run(1.1, at(1), null, at(1), at(1.3));
    assertEquals(3, check.separatedCamera());
    check.reset();
    run(1.1, null, null, null, null);
    assertEquals(0, check.peerCount);
  }
}

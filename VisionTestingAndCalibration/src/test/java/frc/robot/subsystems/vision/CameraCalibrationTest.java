package frc.robot.subsystems.vision;

import static frc.robot.subsystems.vision.VisionPolicy.RejectionReason.*;
import static org.junit.jupiter.api.Assertions.*;

import edu.wpi.first.apriltag.AprilTag;
import edu.wpi.first.apriltag.AprilTagFieldLayout;
import edu.wpi.first.math.geometry.Pose3d;
import frc.robot.Constants.VisionConstants;
import java.util.List;
import org.junit.jupiter.api.Test;

class CameraCalibrationTest {
  @Test void fourSlotsAndIndependentRotatedSurvey() {
    assertEquals(4, VisionConstants.CAMERA_NAMES.length);
    assertEquals(4, java.util.Set.of(VisionConstants.CAMERA_NAMES).size());
    assertEquals(4, VisionConstants.REAL_MOUNTS.size());
    assertEquals(4, VisionConstants.SIM_MOUNTS.size());
    assertFalse(VisionConstants.CUSTOM_FIELD_LAYOUT.getTags().isEmpty());
    var robot = CameraCalibration.surveyedRobot(0, 0, 90);
    var known = CameraCalibration.measured(.21, -.19, .53, -3, -17, 179).orElseThrow();
    Pose3d camera = robot.transformBy(known);
    assertEquals(.19, camera.getX(), 1e-8);
    assertEquals(.21, camera.getY(), 1e-8);
    assertEquals(known, CameraCalibration.mount(robot, camera));
    assertThrows(IllegalArgumentException.class, () -> CameraCalibration.surveyedRobot(-1, 1, 0));
    assertThrows(IllegalArgumentException.class, () -> CameraCalibration.measured(0, 0, 0, 0, 0, 0));
    assertThrows(IllegalArgumentException.class, () -> CameraCalibration.measured(0, 0, 1, 0, 90, 0));
    assertTrue(CameraCalibration.usable(1, .4, .9, 1.1));
    assertFalse(CameraCalibration.usable(1, .4, 1, 1.1));
    assertFalse(CameraCalibration.usable(1, .6, .9, 1.1));
    assertFalse(CameraCalibration.usable(1, .4, .9, 1.3));
  }

  @Test void arbitraryLayoutRequiresDistinctKnownIds() {
    var field = new AprilTagFieldLayout(List.of(new AprilTag(8, new Pose3d()),
        new AprilTag(44, new Pose3d())), 5, 2);
    assertTrue(VisionPolicy.knownMultiTag(List.of((short) 44, (short) 8), field));
    assertFalse(VisionPolicy.knownMultiTag(List.of((short) 8), field));
    assertFalse(VisionPolicy.knownMultiTag(List.of((short) 8, (short) 8), field));
    assertFalse(VisionPolicy.knownMultiTag(List.of((short) 8, (short) 1), field));
  }

  @Test void noFusionFromUnknownMountStaleDuplicateFutureOrDisconnected() {
    var obs = new VisionIO.PoseObservation(1, new Pose3d(), 0, 2, 2, 8);
    assertEquals(ACCEPTED, VisionPolicy.fusionReason(obs, true, true, 1.1, .99));
    assertEquals(UNMEASURED, VisionPolicy.fusionReason(obs, true, false, 1.1, 0));
    assertEquals(DISCONNECTED, VisionPolicy.fusionReason(obs, false, true, 1.1, 0));
    assertEquals(BAD_TIMESTAMP, VisionPolicy.fusionReason(obs, true, true, 1.1, 1));
    assertEquals(BAD_TIMESTAMP, VisionPolicy.fusionReason(obs, true, true, 1.3, 0));
    assertEquals(BAD_TIMESTAMP, VisionPolicy.fusionReason(obs, true, true, .99, 0));
    assertEquals(BAD_DISTANCE, VisionPolicy.rejectionReason(
        new VisionIO.PoseObservation(1, new Pose3d(), 0, 2, 0, 8)));
  }
}

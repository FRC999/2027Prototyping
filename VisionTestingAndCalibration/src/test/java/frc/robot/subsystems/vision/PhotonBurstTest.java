package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;

import edu.wpi.first.apriltag.AprilTag;
import edu.wpi.first.apriltag.AprilTagFieldLayout;
import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.math.geometry.Rotation3d;
import edu.wpi.first.math.geometry.Transform3d;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.photonvision.targeting.MultiTargetPNPResult;
import org.photonvision.targeting.PhotonPipelineResult;
import org.photonvision.targeting.PhotonTrackedTarget;
import org.photonvision.targeting.PnpResult;

class PhotonBurstTest {
  private final AprilTagFieldLayout field = new AprilTagFieldLayout(List.of(
      new AprilTag(12, new Pose3d(5, 1, 1, new Rotation3d())),
      new AprilTag(42, new Pose3d(5, 2, 1, new Rotation3d()))), 6, 3);
  private final VisionIO.VisionIOInputs inputs = new VisionIO.VisionIOInputs();

  private PhotonPipelineResult frame(long time, double x, short second) {
    var lens = new Transform3d(x, 1, 1, new Rotation3d());
    var solve = new MultiTargetPNPResult(new PnpResult(lens, 0), List.of((short) 12, second));
    return new PhotonPipelineResult(time, time, time + 20, 0,
        List.of(new PhotonTrackedTarget(), new PhotonTrackedTarget()), Optional.of(solve));
  }

  @Test void surveyIsAvailableBeforeThereIsAnyRobotPose() {
    VisionIOPhotonVision.processBurst(inputs,
        List.of(frame(100, 3, (short) 42), frame(200, 5, (short) 99)),
        Optional.empty(), field, new HashSet<>());
    assertEquals(3, inputs.rawFieldCamera.getX());
    assertTrue(Double.isFinite(inputs.rawTimestamp));
    assertEquals(0, inputs.poseObservations.length);
    assertEquals(1, inputs.invalidMultiTagCount);
    VisionIOPhotonVision.processBurst(inputs, List.of(), Optional.empty(), field, new HashSet<>());
    assertTrue(Double.isNaN(inputs.rawTimestamp));
  }

  @Test void newestWinsAndDistanceUsesSolvedIdsEvenWithoutPerTargetPnp() {
    var inverse = new Transform3d(-.25, 0, -1, new Rotation3d());
    VisionIOPhotonVision.processBurst(inputs,
        List.of(frame(200, 3, (short) 42), frame(100, 1, (short) 42)),
        Optional.of(inverse), field, new HashSet<>());
    assertEquals(2, inputs.unreadResultCount);
    assertEquals(1, inputs.supersededPoseObservationCount);
    assertEquals(1, inputs.poseObservations.length);
    assertEquals(2.75, inputs.poseObservations[0].pose().getX());
    assertEquals((2 + Math.sqrt(5)) / 2, inputs.poseObservations[0].averageTagDistance(), 1e-9);
    assertEquals(3, inputs.rawFieldCamera.getX());
    assertEquals(inputs.rawTimestamp, inputs.latestTargetObservation.timestampSeconds());
  }
}

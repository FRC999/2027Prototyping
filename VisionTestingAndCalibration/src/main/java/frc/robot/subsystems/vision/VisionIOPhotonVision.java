package frc.robot.subsystems.vision;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.photonvision.PhotonCamera;

import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Transform3d;
import frc.robot.Constants.VisionConstants;

/**
 * Real-hardware PhotonVision camera IO.
 *
 * <p>Idea traceability: this is the official AdvantageKit PhotonVision template implementation (shipped
 * by 1768 Nashoba as {@code VisionIOPhotonVision}), adapted to Team 999's custom field layout.
 *
 * <p>Key points the template gets right and Codex's first pass also did:
 *
 * <p>- {@code getAllUnreadResults()} drains <em>every</em> queued frame, not just the latest. PhotonVision
 * can buffer several frames between 50 Hz robot loops. Robot evidence from {@code 716d7881} showed
 * that retaining a persistent FIFO can leave the estimator hundreds of milliseconds behind and is
 * unsafe. The IO therefore drains the complete NetworkTables queue but presents only the newest
 * solvable pose in that burst to the estimator, while logging how many intermediate poses were
 * superseded.
 *
 * <p>- Multi-tag uses the coprocessor's combined PnP solve directly; single-tag is reconstructed from the
 * known tag pose. The robot pose is obtained by composing the field->camera transform with the inverse of
 * the robot->camera transform.
 *
 * <p>What was intentionally removed vs the 1768 template: 1768 hard-codes a blocklist of game-specific
 * REEFSCAPE tag IDs to ignore for single-tag solves. We have no such game tags, so the blocklist is gone;
 * single-tag quality is instead governed by the ambiguity gate in {@link Vision}.
 */
public class VisionIOPhotonVision implements VisionIO {
  protected final PhotonCamera camera;
  protected final Transform3d robotToCamera;

  public VisionIOPhotonVision(String name, Transform3d robotToCamera) {
    camera = new PhotonCamera(name);
    this.robotToCamera = robotToCamera;
  }

  @Override
  public void updateInputs(VisionIOInputs inputs) {
    inputs.connected = camera.isConnected();

    Set<Short> tagIds = new HashSet<>();
    List<PoseObservation> poseObservations = new ArrayList<>();
    var unreadResults = camera.getAllUnreadResults();
    inputs.unreadResultCount = unreadResults.size();

    boolean sweep = VisionConstants.LOCALIZATION_TRIAL
        && edu.wpi.first.wpilibj.DriverStation.isAutonomousEnabled();
    int frameIndex = 0;
    if (sweep && !unreadResults.isEmpty()) inputs.sweepFrames = new long[4 * unreadResults.size()];
    else if (inputs.sweepFrames.length != 0) inputs.sweepFrames = new long[0];
    for (var result : unreadResults) {
      if (sweep) {
        inputs.sweepFrames[frameIndex++] = result.metadata.captureTimestampMicros;
        inputs.sweepFrames[frameIndex++] = result.metadata.sequenceID;
        inputs.sweepFrames[frameIndex++] = result.targets.size();
        inputs.sweepFrames[frameIndex++] = result.multitagResult.isPresent() ? 1 : 0;
      }
      // Latest simple target bearing (for future boresight aiming, not for fusion).
      if (result.hasTargets()) {
        inputs.latestTargetObservation =
            new TargetObservation(
                Rotation2d.fromDegrees(result.getBestTarget().getYaw()),
                Rotation2d.fromDegrees(result.getBestTarget().getPitch()),
                true,
                result.getTimestampSeconds());
      } else {
        inputs.latestTargetObservation =
            new TargetObservation(Rotation2d.kZero, Rotation2d.kZero, false, result.getTimestampSeconds());
      }

      if (result.multitagResult.isPresent() && !result.targets.isEmpty()) {
        // Multi-tag: coprocessor solved a combined field->camera transform (!isEmpty guards the divide).
        var multitagResult = result.multitagResult.get();
        Transform3d fieldToCamera = multitagResult.estimatedPose.best;
        Transform3d fieldToRobot = fieldToCamera.plus(robotToCamera.inverse());
        Pose3d robotPose = new Pose3d(fieldToRobot.getTranslation(), fieldToRobot.getRotation());

        double totalTagDistance = 0.0;
        for (var target : result.targets) {
          totalTagDistance += target.bestCameraToTarget.getTranslation().getNorm();
        }
        tagIds.addAll(multitagResult.fiducialIDsUsed);

        poseObservations.add(
            new PoseObservation(
                result.getTimestampSeconds(),
                robotPose,
                multitagResult.estimatedPose.ambiguity,
                multitagResult.fiducialIDsUsed.size(),
                totalTagDistance / result.targets.size(),
                // The optional anisotropic model uses the first tag's ray as an approximation.
                multitagResult.fiducialIDsUsed.isEmpty()
                    ? -1
                    : multitagResult.fiducialIDsUsed.get(0)));

      } else if (!result.targets.isEmpty()) {
        // Single-tag: reconstruct robot pose from the known tag pose in our custom layout.
        var target = result.targets.get(0);
        // A 2D-only pipeline sends an identity transform, which cannot locate the robot.
        if (target.bestCameraToTarget.getTranslation().getNorm() == 0.0) continue;
        var tagPose = VisionConstants.CUSTOM_FIELD_LAYOUT.getTagPose(target.fiducialId);
        if (tagPose.isPresent()) {
          Transform3d fieldToTarget =
              new Transform3d(tagPose.get().getTranslation(), tagPose.get().getRotation());
          Transform3d cameraToTarget = target.bestCameraToTarget;
          Transform3d fieldToCamera = fieldToTarget.plus(cameraToTarget.inverse());
          Transform3d fieldToRobot = fieldToCamera.plus(robotToCamera.inverse());
          Pose3d robotPose = new Pose3d(fieldToRobot.getTranslation(), fieldToRobot.getRotation());

          tagIds.add((short) target.fiducialId);
          poseObservations.add(
              new PoseObservation(
                  result.getTimestampSeconds(),
                  robotPose,
                  target.poseAmbiguity,
                  1,
                  cameraToTarget.getTranslation().getNorm(),
                  // Primary tag = THE tag: lets Vision reconstruct cameraToTarget for the trig-solve
                  // strategy without logging a whole extra Transform3d per observation.
                  target.fiducialId));
        }
      }
    }

    if (poseObservations.isEmpty()) {
      inputs.poseObservations = new PoseObservation[0];
      inputs.supersededPoseObservationCount = 0;
    } else {
      PoseObservation newestObservation = poseObservations.get(0);
      for (PoseObservation candidate : poseObservations) {
        if (candidate.timestamp() > newestObservation.timestamp()) {
          newestObservation = candidate;
        }
      }
      inputs.poseObservations = new PoseObservation[] {newestObservation};
      inputs.supersededPoseObservationCount = poseObservations.size() - 1;
    }

    inputs.tagIds = new int[tagIds.size()];
    int i = 0;
    for (int id : tagIds) {
      inputs.tagIds[i++] = id;
    }
  }
}

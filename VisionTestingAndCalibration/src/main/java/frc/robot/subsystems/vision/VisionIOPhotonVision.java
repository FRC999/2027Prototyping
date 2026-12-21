package frc.robot.subsystems.vision;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.photonvision.PhotonCamera;
import org.photonvision.targeting.PhotonPipelineResult;
import edu.wpi.first.apriltag.AprilTagFieldLayout;

import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Transform3d;
import frc.robot.Constants.VisionConstants;

/**
 * Real-hardware PhotonVision camera IO.
 *
 * <p>Idea traceability: this is the official AdvantageKit PhotonVision template implementation (shipped
 * by 1768 Nashoba as {@code VisionIOPhotonVision}), adapted to Team 999's deployed practice layout.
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
  private final Optional<Transform3d> mount;
  private final Optional<Transform3d> cameraToRobot;
  private final Set<Short> tagIds = new HashSet<>();

  public VisionIOPhotonVision(String name, Optional<Transform3d> mount) {
    camera = new PhotonCamera(name);
    this.mount = mount;
    cameraToRobot = mount.map(Transform3d::inverse);
  }

  @Override public Optional<Transform3d> mount() { return mount; }

  @Override
  public void updateInputs(VisionIOInputs inputs) {
    updateInputs(inputs, VisionConstants.CUSTOM_FIELD_LAYOUT);
  }

  /** Also supports a survey-only layout without changing the estimator's field. */
  public void updateInputs(VisionIOInputs inputs, AprilTagFieldLayout field) {
    inputs.connected = camera.isConnected();
    processBurst(inputs, camera.getAllUnreadResults(), cameraToRobot, field, tagIds);
  }

  static void processBurst(VisionIOInputs inputs, List<PhotonPipelineResult> unreadResults,
      Optional<Transform3d> cameraToRobot, AprilTagFieldLayout field, Set<Short> tagIds) {
    inputs.rawTimestamp = Double.NaN;
    inputs.invalidMultiTagCount = 0;
    tagIds.clear();
    PoseObservation newest = null;
    int solved = 0;
    double latestBearing = Double.NEGATIVE_INFINITY;
    inputs.unreadResultCount = unreadResults.size();

    for (var result : unreadResults) {
      if (!Double.isFinite(result.getTimestampSeconds())) continue;
      // Latest simple target bearing (for future boresight aiming, not for fusion).
      if (result.getTimestampSeconds() >= latestBearing) {
        latestBearing = result.getTimestampSeconds();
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
      }

      PoseObservation candidate;
      if (result.multitagResult.isPresent() && !result.targets.isEmpty()) {
        // Multi-tag: coprocessor solved a combined field->camera transform (!isEmpty guards the divide).
        var multitagResult = result.multitagResult.get();
        var ids = multitagResult.fiducialIDsUsed;
        if (!VisionPolicy.knownMultiTag(ids, field)) {
          inputs.invalidMultiTagCount++;
          continue;
        }
        tagIds.addAll(ids);
        Transform3d fieldToCamera = multitagResult.estimatedPose.best;
        if (!Double.isFinite(inputs.rawTimestamp) || result.getTimestampSeconds() > inputs.rawTimestamp) {
          inputs.rawTimestamp = result.getTimestampSeconds();
          inputs.rawFieldCamera = new Pose3d(fieldToCamera.getTranslation(), fieldToCamera.getRotation());
        }
        if (cameraToRobot.isEmpty()) continue;
        Transform3d fieldToRobot = fieldToCamera.plus(cameraToRobot.orElseThrow());
        Pose3d robotPose = new Pose3d(fieldToRobot.getTranslation(), fieldToRobot.getRotation());

        // MultiTag need not run per-target PnP. Compute distance from the solved lens
        // center to the layout tags actually used, independent of other detections.
        double total = 0;
        for (short id : ids) {
          total += field.getTagPose(id).orElseThrow()
              .getTranslation().getDistance(fieldToCamera.getTranslation());
        }
        candidate = new PoseObservation(result.getTimestampSeconds(), robotPose,
            multitagResult.estimatedPose.ambiguity, ids.size(), total / ids.size(), ids.get(0));
      } else if (!result.targets.isEmpty()) {
        // Single-tag: reconstruct robot pose from the known tag pose in our custom layout.
        var target = result.targets.get(0);
        var tagPose = field.getTagPose(target.fiducialId);
        if (tagPose.isEmpty()) continue;
        tagIds.add((short) target.fiducialId);
        if (cameraToRobot.isEmpty()) continue;
        Transform3d cameraToTarget = target.bestCameraToTarget;
        Pose3d robotPose = tagPose.get().transformBy(cameraToTarget.inverse())
            .transformBy(cameraToRobot.orElseThrow());
        candidate = new PoseObservation(result.getTimestampSeconds(), robotPose,
            target.poseAmbiguity, 1, cameraToTarget.getTranslation().getNorm(), target.fiducialId);
      } else {
        continue;
      }
      solved++;
      if (newest == null || candidate.timestamp() > newest.timestamp()) newest = candidate;
    }
    inputs.poseObservations = newest == null ? new PoseObservation[0] : new PoseObservation[] {newest};
    inputs.supersededPoseObservationCount = Math.max(0, solved - 1);

    inputs.tagIds = new int[tagIds.size()];
    int i = 0;
    for (int id : tagIds) {
      inputs.tagIds[i++] = id;
    }
  }
}

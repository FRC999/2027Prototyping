package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;

import edu.wpi.first.apriltag.AprilTagFieldLayout;
import frc.robot.Constants.AutoConstants;
import frc.robot.Constants.VisionConstants;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class VisionFieldTest {
  @Test
  void robotAndPhotonVisionUseTheSamePracticeSurvey() throws IOException {
    var survey = new AprilTagFieldLayout(
        Path.of("src/main/deploy", VisionConstants.APRILTAG_LAYOUT_RESOURCE));
    var robot = VisionConstants.CUSTOM_FIELD_LAYOUT;
    assertEquals(7.5, survey.getFieldLength());
    assertEquals(5.0, survey.getFieldWidth());
    assertEquals(survey.getFieldLength(), robot.getFieldLength());
    assertEquals(survey.getFieldWidth(), robot.getFieldWidth());
    assertEquals(Set.of(17, 18, 19, 20, 21, 24, 25, 26, 27, 28, 29, 30, 31, 32),
        survey.getTags().stream().map(t -> t.ID).collect(Collectors.toSet()));
    assertEquals(survey.getTags().size(), robot.getTags().size());
    // Pin measured coordinates even if both copies regress together.
    var tag17 = survey.getTagPose(17).orElseThrow();
    var tag28 = survey.getTagPose(28).orElseThrow();
    assertEquals(4.158, tag17.getY(), 1e-12);
    assertEquals(3.746, tag28.getY(), 1e-12);
    for (var tag : List.of(tag17, tag28)) {
      assertEquals(7.5, tag.getX(), 1e-12);
      assertEquals(0.305, tag.getZ(), 1e-12);
      assertEquals(Math.PI, tag.getRotation().getZ(), 1e-12);
    }
    assertEquals(3.5682, survey.getTagPose(32).orElseThrow().getX(), 1e-12);
    var tag18 = survey.getTagPose(18).orElseThrow();
    var tag27 = survey.getTagPose(27).orElseThrow();
    assertEquals(1.437, tag18.getX(), 1e-12);
    assertEquals(1.789, tag27.getX(), 1e-12);
    for (var tag : List.of(tag18, tag27)) {
      assertEquals(0, tag.getY(), 1e-12);
      assertEquals(0.92, tag.getZ(), 1e-12);
      assertEquals(0, tag.getRotation().minus(survey.getTagPose(31).orElseThrow().getRotation())
          .getAngle(), 1e-12);
    }
    var tag25 = survey.getTagPose(25).orElseThrow();
    var tag26 = survey.getTagPose(26).orElseThrow();
    assertEquals(1.99, tag25.getX(), 1e-12);
    assertEquals(2.3456, tag26.getX(), 1e-12);
    for (var tag : List.of(tag25, tag26)) {
      assertEquals(5.0, tag.getY(), 1e-12);
      assertEquals(0.947, tag.getZ(), 1e-12);
      assertEquals(0, tag.getRotation().minus(survey.getTagPose(24).orElseThrow().getRotation())
          .getAngle(), 1e-12);
    }
    assertEquals(0.989, survey.getTagPose(19).orElseThrow().getY(), 1e-12);
    assertEquals(0.633, survey.getTagPose(20).orElseThrow().getY(), 1e-12);
    assertEquals(0.556, survey.getTagPose(29).orElseThrow().getZ(), 1e-12);
    for (var tag : survey.getTags()) {
      var actual = robot.getTagPose(tag.ID).orElseThrow();
      assertEquals(tag.pose.getTranslation(), actual.getTranslation(), "Tag " + tag.ID);
      assertEquals(0.0, tag.pose.getRotation().minus(actual.getRotation()).getAngle(), 1e-12);
    }
  }

  @Test
  void measuredMountUsesMetersAndConvertsAllThreeAnglesFromDegrees() {
    var camera = VisionConstants.measuredCamera("test", -0.17, 0.23, 0.32, -4, 11, 122);
    var mount = camera.mount().orElseThrow();
    assertEquals("test", camera.name());
    assertEquals(-0.17, mount.getX());
    assertEquals(0.23, mount.getY());
    assertEquals(0.32, mount.getZ());
    assertEquals(Math.toRadians(-4), mount.getRotation().getX(), 1e-12);
    assertEquals(Math.toRadians(11), mount.getRotation().getY(), 1e-12);
    assertEquals(Math.toRadians(122), mount.getRotation().getZ(), 1e-12);
    assertTrue(VisionConstants.cameraMount(-1).isEmpty());
    assertTrue(VisionConstants.cameraMount(VisionConstants.CAMERAS.size()).isEmpty());
  }

  @Test
  void mapDoesNotExpandTheLegacyAutonomousTest() {
    assertEquals(3.6, AutoConstants.HOLONOMIC_MAX_TARGET_Y_METERS);
    assertEquals(6.0, VisionConstants.TAG_BOARD_X_METERS);
  }
}

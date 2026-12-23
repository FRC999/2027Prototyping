package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;

import edu.wpi.first.apriltag.AprilTagFieldLayout;
import frc.robot.Constants.AutoConstants;
import frc.robot.Constants.VisionConstants;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class VisionFieldTest {
  @Test
  void robotAndPhotonVisionUseTheSameDecember21Survey() throws IOException {
    var survey = new AprilTagFieldLayout(
        Path.of("src/main/deploy", VisionConstants.APRILTAG_LAYOUT_RESOURCE));
    var robot = VisionConstants.CUSTOM_FIELD_LAYOUT;
    assertEquals(7.5, survey.getFieldLength());
    assertEquals(5.0, survey.getFieldWidth());
    assertEquals(survey.getFieldLength(), robot.getFieldLength());
    assertEquals(survey.getFieldWidth(), robot.getFieldWidth());
    assertEquals(Set.of(19, 20, 21, 24, 29, 30, 31, 32),
        survey.getTags().stream().map(t -> t.ID).collect(Collectors.toSet()));
    assertEquals(survey.getTags().size(), robot.getTags().size());
    for (var tag : survey.getTags()) {
      var actual = robot.getTagPose(tag.ID).orElseThrow();
      assertEquals(tag.pose.getTranslation(), actual.getTranslation(), "Tag " + tag.ID);
      assertEquals(0.0, tag.pose.getRotation().minus(actual.getRotation()).getAngle(), 1e-12);
    }
  }

  @Test
  void mapDoesNotExpandTheLegacyAutonomousTest() {
    assertEquals(3.6, AutoConstants.HOLONOMIC_MAX_TARGET_Y_METERS);
    assertEquals(6.0, VisionConstants.TAG_BOARD_X_METERS);
  }
}

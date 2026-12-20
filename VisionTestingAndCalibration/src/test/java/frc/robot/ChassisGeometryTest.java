package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import frc.robot.Constants.SwerveConstants;
import frc.robot.Constants.SwerveConstants.ModuleConfig;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ChassisGeometryTest {
  @Test
  void measuredPivotSpacingAndCornerSignsMatchPathPlanner() throws IOException {
    JsonNode settings = new ObjectMapper().readTree(
        Path.of("src/main/deploy/pathplanner/settings.json").toFile());
    assertEquals(0.567, SwerveConstants.TRACK_WIDTH_METERS);
    assertEquals(0.565, SwerveConstants.WHEEL_BASE_METERS);
    assertEquals(SwerveConstants.TRACK_WIDTH_METERS, settings.required("robotTrackwidth").asDouble());

    checkCorner(settings, "fl", SwerveConstants.FRONT_LEFT,   0.2825,  0.2835);
    checkCorner(settings, "fr", SwerveConstants.FRONT_RIGHT,  0.2825, -0.2835);
    checkCorner(settings, "bl", SwerveConstants.BACK_LEFT,   -0.2825,  0.2835);
    checkCorner(settings, "br", SwerveConstants.BACK_RIGHT,  -0.2825, -0.2835);
  }

  private static void checkCorner(JsonNode settings, String corner, ModuleConfig module,
                                  double x, double y) {
    assertEquals(x, module.xMeters(), corner + " CTRE X");
    assertEquals(y, module.yMeters(), corner + " CTRE Y");
    assertEquals(x, settings.required(corner + "ModuleX").asDouble(), corner + " PathPlanner X");
    assertEquals(y, settings.required(corner + "ModuleY").asDouble(), corner + " PathPlanner Y");
  }
}

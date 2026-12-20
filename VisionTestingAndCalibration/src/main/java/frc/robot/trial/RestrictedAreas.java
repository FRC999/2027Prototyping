package frc.robot.trial;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;

/** Immutable startup snapshot. One reviewed digest pins both the areas and the exact camera file. */
record RestrictedAreas(String status, String fieldHash, String areasHash, List<TrialCourse.Box> boxes,
                       TrialCourse course) {
  private static final ObjectMapper JSON = new ObjectMapper()
      .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
      .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

  static String hash(byte[] file) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  boolean ready() { return status.equals("LOADED"); }

  static RestrictedAreas load(Path layout, double length, double width, boolean simulation,
                              String approvedDigest, TrialSettings.Motion motion) {
    String field = "", digest = "";
    try {
      field = hash(Files.readAllBytes(layout));
      byte[] file = Files.readAllBytes(layout.resolveSibling("practice-areas.json"));
      digest = hash(file);
      JsonNode root = JSON.readTree(file);
      var version = root.path("version");
      var areas = root.path("areas");
      if (!root.isObject() || root.size() != 4 || !version.isInt() || version.intValue() != 2
          || !areas.isArray() || areas.isEmpty() || !LocalizationHealth.positive(length, width))
        return new RestrictedAreas("INVALID_AREAS", field, digest, List.of(), null);
      if (!field.equalsIgnoreCase(root.path("fieldSha256").textValue()))
        return new RestrictedAreas("FIELD_MISMATCH", field, digest, List.of(), null);

      JsonNode plan = root.path("course");
      double x = number(plan, "x"), y = number(plan, "y"), heading = number(plan, "heading");
      double step = number(plan, "step"), turn = number(plan, "turn");
      double clearance = number(plan, "clearance"), corridor = number(plan, "corridor");
      if (!plan.isObject() || plan.size() != 7 || !Double.isFinite(x + y + heading)
          || x < 0 || x > length || y < 0 || y > width || Math.abs(heading) > 180
          || !LocalizationHealth.positive(step, turn, clearance, corridor, clearance + corridor)
          || step > Math.hypot(length, width) || turn >= 180)
        return new RestrictedAreas("INVALID_PLAN", field, digest, List.of(), null);

      var names = new HashSet<String>();
      var boxes = new ArrayList<TrialCourse.Box>();
      for (JsonNode area : areas) {
        String name = area.path("name").textValue();
        var box = new TrialCourse.Box(number(area, "xMin"), number(area, "yMin"),
            number(area, "xMax"), number(area, "yMax"), name);
        if (area.size() != 5 || name == null || name.isBlank() || name.length() > 48
            || !names.add(name.strip()) || !box.valid() || box.xMin() < 0 || box.yMin() < 0
            || box.xMax() > length || box.yMax() > width)
          return new RestrictedAreas("INVALID_AREA_" + (boxes.size() + 1), field, digest, List.of(), null);
        boxes.add(box);
      }
      if (!simulation && !digest.equalsIgnoreCase(approvedDigest))
        return new RestrictedAreas("REVIEW_AREAS", field, digest, List.of(), null);
      var approved = List.copyOf(boxes);
      TrialCourse course = null;
      if (motion != null) {
        if (clearance != motion.clearance() || corridor != motion.corridor())
          return new RestrictedAreas("MARGIN_MISMATCH", field, digest, List.of(), null);
        course = new TrialCourse(new Pose2d(x, y, Rotation2d.fromDegrees(heading)), step, turn,
            motion.speed(), motion.acceleration(), motion.yawRateDeg(), motion.yawAccelDeg(),
            motion.clearance(), motion.corridor(), motion.startTolerance(), motion.headingToleranceDeg(),
            approved);
        if (!course.valid())
          return new RestrictedAreas("COURSE_LOCKED", field, digest, List.of(), null);
      }
      return new RestrictedAreas("LOADED", field, digest, approved, course);
    } catch (IOException e) {
      return new RestrictedAreas("READ_AREA_FILES", field, digest, List.of(), null);
    }
  }

  private static double number(JsonNode area, String key) {
    var value = area.path(key);
    return value.isNumber() ? value.doubleValue() : Double.NaN;
  }
}

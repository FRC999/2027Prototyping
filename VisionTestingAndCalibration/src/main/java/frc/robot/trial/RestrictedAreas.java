package frc.robot.trial;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
record RestrictedAreas(String status, String fieldHash, String areasHash, List<TrialCourse.Box> boxes) {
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
                              String approvedDigest) {
    String field = "", digest = "";
    try {
      field = hash(Files.readAllBytes(layout));
      byte[] file = Files.readAllBytes(layout.resolveSibling("practice-areas.json"));
      digest = hash(file);
      JsonNode root = JSON.readTree(file);
      var version = root.path("version");
      var areas = root.path("areas");
      if (!root.isObject() || root.size() != 3 || !version.isInt() || version.intValue() != 1
          || !areas.isArray() || areas.isEmpty() || !LocalizationHealth.positive(length, width))
        return new RestrictedAreas("INVALID_AREAS", field, digest, List.of());
      if (!field.equalsIgnoreCase(root.path("fieldSha256").textValue()))
        return new RestrictedAreas("FIELD_MISMATCH", field, digest, List.of());

      var names = new HashSet<String>();
      var boxes = new ArrayList<TrialCourse.Box>();
      for (JsonNode area : areas) {
        String name = area.path("name").textValue();
        var box = new TrialCourse.Box(number(area, "xMin"), number(area, "yMin"),
            number(area, "xMax"), number(area, "yMax"), name);
        if (area.size() != 5 || name == null || name.isBlank() || name.length() > 48
            || !names.add(name.strip()) || !box.valid() || box.xMin() < 0 || box.yMin() < 0
            || box.xMax() > length || box.yMax() > width)
          return new RestrictedAreas("INVALID_AREA_" + (boxes.size() + 1), field, digest, List.of());
        boxes.add(box);
      }
      if (!simulation && !digest.equalsIgnoreCase(approvedDigest))
        return new RestrictedAreas("REVIEW_AREAS", field, digest, List.of());
      return new RestrictedAreas("LOADED", field, digest, List.copyOf(boxes));
    } catch (IOException e) {
      return new RestrictedAreas("READ_AREA_FILES", field, digest, List.of());
    }
  }

  private static double number(JsonNode area, String key) {
    var value = area.path(key);
    return value.isNumber() ? value.doubleValue() : Double.NaN;
  }
}

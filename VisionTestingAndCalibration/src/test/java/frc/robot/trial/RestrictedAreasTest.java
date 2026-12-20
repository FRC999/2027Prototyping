package frc.robot.trial;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RestrictedAreasTest {
  @TempDir Path dir;
  private Path field, file;
  private String valid;

  @BeforeEach void setup() throws IOException {
    field = Files.writeString(dir.resolve("practice-field.json"), "exact layout bytes");
    file = dir.resolve("practice-areas.json");
    valid = """
        {"version":2,"fieldSha256":"%s",
         "course":{"x":2.5,"y":2,"heading":0,"step":0.6,"turn":15,"clearance":0.65,"corridor":0.25},"areas":[
          {"name":"Pillar","xMin":3.95,"yMin":1.9,"xMax":4.1,"yMax":2.1},
          {"name":"Wall","xMin":0,"yMin":0,"xMax":0.1,"yMax":4}]}
        """.formatted(RestrictedAreas.hash(Files.readAllBytes(field)));
  }

  private RestrictedAreas load(boolean sim, String hash) {
    return RestrictedAreas.load(field, 8, 4, sim, hash, TrialSettings.SIM_MOTION);
  }

  @Test void reviewCoversBothFilesAndRuntimeUsesMeasuredFootprints() throws IOException {
    assertEquals("READ_AREA_FILES", load(true, "").status());
    Files.writeString(file, valid);
    var sim = load(true, "");
    assertTrue(sim.ready());
    assertEquals(2, sim.boxes().size());
    assertEquals("REVIEW_AREAS", load(false, "").status());
    var approved = load(false, sim.areasHash().toUpperCase());
    assertTrue(approved.ready());
    var c = approved.course();
    assertEquals("Leg 1 / Pillar", c.blocker(TrialCourse.Route.FORWARD, 8, 4));
    assertFalse(c.approved(TrialCourse.Route.FOLLOW_FORWARD, 8, 4));
    assertTrue(c.approved(TrialCourse.Route.REVERSE, 8, 4));
    var end = c.targets(TrialCourse.Route.FORWARD).get(0);
    assertTrue(c.clear(c.start(), end, 8, 4, 0));
    assertFalse(c.clear(end, new edu.wpi.first.math.geometry.Pose2d(
        3.4, 2, c.start().getRotation()), 8, 4, 0));
    Files.writeString(file, valid.replace("3.95","3.5"));
    assertFalse(load(false, sim.areasHash()).ready());
    Files.writeString(field, "changed layout");
    assertEquals("FIELD_MISMATCH", load(true, "").status());
  }

  @Test void rejectEntireFileOnAnyBadRowOrMalformedSchema() throws IOException {
    for (String sample : new String[] { "", "null", "{}", valid + "{}", valid.replace("2,", "1,"),
        valid.replace("Wall","Pillar"), valid.replace("Wall"," "), valid.replace("0.1","0"),
        valid.replace("0.1","-1"), valid.replace("0.1","9"), valid.replace("0.1","\"0.1\""),
        valid.replace("\"yMax\":4","\"yMax\":5"), valid.replace("\"xMin\":0","\"xMin\":0,\"xMin\":1"),
        valid.replaceAll("(?s)\\[.*\\]", "[]") }) {
      Files.writeString(file, sample);
      var loaded = load(true, "");
      assertFalse(loaded.ready(), sample);
      assertTrue(loaded.boxes().isEmpty());
    }
  }

  @Test void onlyReviewedGeometryCanSupplyTargets() throws IOException {
    Files.writeString(file, valid);
    String digest = load(true, "").areasHash();
    assertNull(RestrictedAreas.load(field, 8, 4, false, digest, null).course());
    for (String sample : new String[] {valid.replace("0.65", "0.6"), valid.replace("0.25", "0.3")}) {
      Files.writeString(file, sample);
      assertEquals("MARGIN_MISMATCH", load(true, "").status());
      assertNull(load(true, "").course());
    }
    for (String sample : new String[] { valid.replace("2.5", "9"), valid.replace("2.5", "-1"),
        valid.replace("\"y\":2", "\"y\":5"), valid.replace("\"y\":2", "\"y\":-1"),
        valid.replace("\"heading\":0", "\"heading\":181"), valid.replace("heading","unknown"),
        valid.replace("0.6,", "0,"), valid.replace("0.6,", "10,"), valid.replace("15,", "180,"),
        valid.replace("15,", "\"15\","), valid.replace("\"step\":", "\"speed\":1,\"step\":"),
        valid.replace("\"x\":2.5,", ""), valid.replace("\"course\"", "\"bad\"") }) {
      Files.writeString(file, sample);
      assertEquals("INVALID_PLAN", load(true, "").status(), sample);
    }
    Files.writeString(file, valid.replace("0.6,", "0.2,"));
    assertEquals("COURSE_LOCKED", load(true, "").status());
    Files.writeString(file, valid.replace("2.5", "2.7"));
    assertEquals("REVIEW_AREAS", load(false, digest).status());
    assertEquals(2.7, load(false, load(true, "").areasHash()).course().start().getX());
  }

  // The offline browser test reads this same independently specified rotated course.
  @Test void previewAndRobotAgreeOnEveryLegAndFirstBlocker() throws IOException {
    var json = new com.fasterxml.jackson.databind.ObjectMapper();
    var fixture = json.readTree(getClass().getResourceAsStream("/preview.json"));
    var root = (com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(valid);
    root.set("course", fixture.get("course"));
    root.set("areas", fixture.get("areas"));
    Files.writeString(file, root.toString());
    var c = RestrictedAreas.load(field, 8, 4, true, "",
        new TrialSettings.Motion(.45,.7,35,90,.15,.1,.05,5)).course();
    for (var route : TrialCourse.Route.values()) {
      if (route == TrialCourse.Route.NONE) continue;
      var poses = c.targets(route);
      var expected = fixture.path("expected").path(route.name());
      assertEquals(expected.size(), poses.size(), route.name());
      for (int i = 0; i < poses.size(); i++) {
        var target = poses.get(i);
        assertArrayEquals(json.treeToValue(expected.get(i), double[].class),
            new double[] {target.getX(),target.getY(),target.getRotation().getDegrees()}, 1e-9);
      }
      assertEquals(fixture.path("blocked").path(route.name()).asText(""), c.blocker(route,8,4));
    }
  }
}

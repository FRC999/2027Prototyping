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
        {"version":1,"fieldSha256":"%s","areas":[
          {"name":"Pillar","xMin":3.95,"yMin":1.9,"xMax":4.1,"yMax":2.1},
          {"name":"Wall","xMin":0,"yMin":0,"xMax":0.1,"yMax":4}]}
        """.formatted(RestrictedAreas.hash(Files.readAllBytes(field)));
  }

  private RestrictedAreas load(boolean sim, String hash) {
    return RestrictedAreas.load(field, 8, 4, sim, hash);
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
    var c = TrialSettings.SIM_COURSE.withAreas(approved.boxes());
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
    for (String sample : new String[] { "", "null", "{}", valid + "{}", valid.replace("1,", "2,"),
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
}

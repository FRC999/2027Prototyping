package frc.robot.subsystems;

import static frc.robot.subsystems.WheelCalibration.Action.*;
import static frc.robot.subsystems.WheelCalibration.State.*;
import static org.junit.jupiter.api.Assertions.*;

import frc.robot.subsystems.WheelCalibration.Reading;
import org.junit.jupiter.api.Test;

class WheelCalibrationTest {
  private final WheelCalibration capture = new WheelCalibration();

  private Reading[] frame(int tick) {
    return new Reading[] {
      new Reading(-0.003, tick, -0.474),
      new Reading(0.01, tick, -0.498),
      new Reading(tick % 2 == 0 ? 0.499 : -0.499, tick, 0.125),
      new Reading(tick * 0.0001, tick, 0.002)
    };
  }

  @Test void independentFreshSamplesAndPasteReadyOffsets() {
    capture.update(frame(0), NONE);
    assertEquals(READY, capture.state());
    capture.update(frame(0), CAPTURE);
    for (int t = 1; t <= 20; t++) {
      var values = frame(t);
      values[1] = frame(t - 1)[1];
      capture.update(values, NONE);
      capture.update(values, NONE);
    }
    assertEquals(SAMPLING, capture.state());
    assertEquals(19, capture.progress());
    assertEquals("", capture.result(0));
    capture.update(frame(21), NONE);
    assertEquals(FROZEN, capture.state());
    assertEquals("-0.471000000000", capture.result(0));
    assertEquals("0.492000000000", capture.result(1));
    assertEquals("-0.375000000000", capture.result(2));
    assertEquals("0.000950000000", capture.result(3));
    capture.unavailable();
    capture.update(frame(200), CAPTURE);
    assertEquals(FROZEN, capture.state());
    assertEquals("0.000950000000", capture.result(3));
    capture.update(frame(201), RESET);
    assertEquals(READY, capture.state());
    for (int i = 0; i < 4; i++) assertEquals("", capture.result(i));
    capture.update(frame(202), CAPTURE);
    assertEquals(0, capture.progress());
  }

  @Test void interruptionAndBadReadingsDiscardOnlyPartialCapture() {
    capture.update(frame(0), CAPTURE);
    capture.update(frame(1), NONE);
    capture.unavailable();
    assertEquals(WAITING, capture.state());
    for (Reading bad : new Reading[] {null, new Reading(Double.NaN, 1, 0),
        new Reading(0, Double.NaN, 0), new Reading(0, 1, Double.NaN)}) {
      var values = frame(2);
      values[3] = bad;
      capture.update(values, CAPTURE);
      assertEquals(WAITING, capture.state());
    }
    capture.update(frame(3), NONE);
    assertEquals(READY, capture.state());
    capture.update(frame(4), CAPTURE);
    assertEquals(0, capture.progress());
  }
}

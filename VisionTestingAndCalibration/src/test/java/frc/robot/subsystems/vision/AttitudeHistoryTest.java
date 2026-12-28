package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import edu.wpi.first.math.geometry.Rotation3d;

class AttitudeHistoryTest {
  @Test void captureTimeInterpolationWrapAndAxisOrder() {
    var history = new AttitudeHistory();
    history.add(1, new Rotation3d(0, 0, Math.toRadians(179)));
    history.add(1.1, new Rotation3d(0, 0, Math.toRadians(-179)));
    var camera = new Rotation3d(Math.toRadians(2), Math.toRadians(-4), Math.toRadians(-175));
    assertArrayEquals(new double[] {5,-4,2},
        AttitudeHistory.differences(camera, history.at(1.05).orElseThrow()), 1e-8);
    assertTrue(history.at(.99).isEmpty());
    assertTrue(history.at(1.11).isEmpty());
    history.add(1.4, Rotation3d.kZero);
    assertTrue(history.at(1.2).isEmpty());
    history.clear();
    history.add(Double.NaN, Rotation3d.kZero);
    assertTrue(history.at(1.1).isEmpty());
  }
}

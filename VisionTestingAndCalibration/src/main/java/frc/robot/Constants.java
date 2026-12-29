package frc.robot;

import static edu.wpi.first.units.Units.Amps;
import static edu.wpi.first.units.Units.Inches;
import static edu.wpi.first.units.Units.KilogramSquareMeters;
import static edu.wpi.first.units.Units.MetersPerSecond;
import static edu.wpi.first.units.Units.Volts;

import java.util.List;
import java.util.Optional;

import com.ctre.phoenix6.CANBus;
import com.ctre.phoenix6.configs.CANcoderConfiguration;
import com.ctre.phoenix6.configs.CurrentLimitsConfigs;
import com.ctre.phoenix6.configs.Pigeon2Configuration;
import com.ctre.phoenix6.configs.Slot0Configs;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.signals.StaticFeedforwardSignValue;
import com.ctre.phoenix6.swerve.SwerveDrivetrainConstants;
import com.ctre.phoenix6.swerve.SwerveModule.DriveRequestType;
import com.ctre.phoenix6.swerve.SwerveModuleConstants.ClosedLoopOutputType;
import com.ctre.phoenix6.swerve.SwerveModuleConstants.DriveMotorArrangement;
import com.ctre.phoenix6.swerve.SwerveModuleConstants.SteerFeedbackType;
import com.ctre.phoenix6.swerve.SwerveModuleConstants.SteerMotorArrangement;
import com.ctre.phoenix6.swerve.SwerveModuleConstantsFactory;
import com.ctre.phoenix6.swerve.SwerveRequest;
import com.pathplanner.lib.path.PathConstraints;

import edu.wpi.first.apriltag.AprilTag;
import edu.wpi.first.apriltag.AprilTagFieldLayout;
import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Rotation3d;
import edu.wpi.first.math.geometry.Transform3d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.geometry.Translation3d;
import edu.wpi.first.units.measure.Current;
import edu.wpi.first.units.measure.Distance;
import edu.wpi.first.units.measure.LinearVelocity;
import edu.wpi.first.units.measure.MomentOfInertia;
import edu.wpi.first.units.measure.Voltage;

/**
 * Central configuration for the 2027 vision/localization prototype.
 *
 * <p>Idea traceability:
 *
 * <p>- Team 999 2026 Worlds drivetrain with measured pivot spacing and laser-aligned
 * CANcoder offsets from December 20, 2026.
 *
 * <p>- CTRE Phoenix 6 examples: The swerve constants are expressed through CTRE's
 * {@link SwerveModuleConstantsFactory} and {@link SwerveDrivetrainConstants}, matching the Phoenix
 * 6 generated-project shape instead of hand-writing a separate kinematics stack.
 *
 * <p>- 6328/Northstar-style localization work: Vision constants are separated from drivetrain
 * constants, and every uncertainty/rejection threshold is explicit so log review can tune the
 * estimator policy without hunting through control code.
 */
public final class Constants {
  private Constants() {}

  public static final class OperatorConstants {
    private OperatorConstants() {}

    public static final int DRIVER_CONTROLLER_PORT = 0;
    public static final double STICK_DEADBAND = 0.05;
    public static final double SLOW_MODE_SCALE = 0.35;
  }

  public static final class WheelCalibrationConstants {
    private WheelCalibrationConstants() {}

    public static final int SAMPLE_COUNT = 20;
    public static final double MAX_ANGLE_AGE_SECONDS = 0.10;
    public static final double MAX_STATUS_AGE_SECONDS = 1.0;
    public static final double CONFIG_TIMEOUT_SECONDS = 0.10;
    public static final double CONFIG_RETRY_SECONDS = 1.0;
    public static final double DISPLAY_PERIOD_SECONDS = 0.10;
  }

  public static final class SwerveConstants {
    private SwerveConstants() {}

    /**
     * CTRE odometry update rate for the drivetrain estimator. The project keeps this higher than
     * the normal 50 Hz robot loop so time-aligned vision samples have a dense odometry history to
     * fuse against.
     *
     * <p>Idea traceability: mirrors the "odometry first, vision corrects pose history" principle
     * used by 6328/Northstar and other high-performing localization stacks.
     */
    /**
     * roboRIO/CANivore odometry sampling rate -- this is the rate CTRE's background thread reads the
     * Pigeon + drive/steer encoders over the CAN FD bus. It is NOT a camera or Orange Pi rate.
     *
     * <p>Important hardware note (Team 999 has Orange Pis, not a 6328-style Mac mini): the cameras /
     * PhotonVision run at their own ~30-50 fps on the Orange Pis and publish over NetworkTables. Each
     * (much slower) camera frame is fused by timestamp against this dense 250 Hz odometry history. So
     * raising this to 250 Hz asks nothing of the Orange Pi -- it is pure roboRIO + CANivore work, which
     * is exactly what 6328/3467/5687 do on the roboRIO. Codex used 100 Hz.
     */
    public static final double ODOMETRY_UPDATE_FREQUENCY_HZ = 250.0;
    // The precision controller uses the Pigeon's mount-corrected Z-world angular velocity instead
    // of module-kinematic omega. Phoenix 6 publishes this signal at 100 Hz by default on CAN FD; set
    // it explicitly so a later bus-optimization change cannot silently reduce the control input.
    public static final double PIGEON_YAW_RATE_UPDATE_FREQUENCY_HZ = 100.0;
    public static final double POSE_HISTORY_SECONDS = 0.6;

    // Steering pivot spans and centered bare frame, measured on the 2026 Worlds chassis.
    public static final double TRACK_WIDTH_METERS = 0.567;
    public static final double WHEEL_BASE_METERS = 0.565;
    public static final double FRAME_WIDTH_METERS = 0.6985;
    public static final double FRAME_LENGTH_METERS = 0.6985;
    public static final double MAX_SPEED_METERS_PER_SECOND = 5.21;
    public static final double MAX_ANGULAR_RATE_RADIANS_PER_SECOND = 2.0 * Math.PI;
    public static final double DRIVE_DEADBAND_RATIO = 0.04;
    public static final double ROTATION_DEADBAND_RATIO = 0.05;

    /**
     * 2026 CANivore bus. The hoot log path enables CTRE low-level signal capture during bring-up.
     *
     * <p>Idea traceability: CTRE Phoenix 6 examples use CANBus objects and hoot logging as the
     * vendor-supported path for debugging device traffic and sim replay.
     */
    public static final CANBus CAN_BUS = new CANBus("can", "./logs/vision-test.hoot");
    public static final int PIGEON_ID = 40;
    public static final Pigeon2Configuration PIGEON_CONFIGS = null;

    /**
     * Initial closed-loop steering gains for the 2026 Worlds chassis.
     *
     * <p>Idea traceability: CTRE generated swerve projects keep gains in the module factory so each
     * module is created consistently.
     */
    public static final Slot0Configs STEER_GAINS = new Slot0Configs()
        .withKP(100.0)
        .withKI(0.0)
        .withKD(0.5)
        .withKS(0.1)
        .withKV(2.49)
        .withKA(0.0)
        .withStaticFeedforwardSign(StaticFeedforwardSignValue.UseClosedLoopSign);

    // The controlled 2026-08-24 0.20 V/rps experiment increased physical overshoot to 0.03 m,
    // lengthened the command, and increased velocity reversals in 20011a08. Restore the generated
    // 0.10 V/rps value; do not try another low-level gain without translation characterization.
    public static final double DRIVE_KP = 0.10;
    public static final double DRIVE_KI = 0.0;
    public static final double DRIVE_KD = 0.0;
    public static final double DRIVE_KS = 0.0;
    public static final double DRIVE_KV = 0.124;
    public static final double DRIVE_KA = 0.0;
    public static final Slot0Configs DRIVE_GAINS = new Slot0Configs()
        .withKP(DRIVE_KP)
        .withKI(DRIVE_KI)
        .withKD(DRIVE_KD)
        .withKS(DRIVE_KS)
        .withKV(DRIVE_KV)
        .withKA(DRIVE_KA);

    public static final TalonFXConfiguration DRIVE_INITIAL_CONFIGS = new TalonFXConfiguration();
    public static final TalonFXConfiguration STEER_INITIAL_CONFIGS = new TalonFXConfiguration()
        .withCurrentLimits(
            new CurrentLimitsConfigs()
                .withStatorCurrentLimit(Amps.of(60))
                .withStatorCurrentLimitEnable(true));
    public static final CANcoderConfiguration CANCODER_INITIAL_CONFIGS = new CANcoderConfiguration();

    public static final double DRIVE_GEAR_RATIO = 6.03;
    public static final double STEER_GEAR_RATIO = 26.09090909090909;
    public static final double COUPLE_RATIO = 3.0;
    // Worlds rolling radius, pending a new travel measurement on the current wheels.
    public static final Distance WHEEL_RADIUS = Inches.of(2.0 * 0.97883494);
    public static final Current SLIP_CURRENT = Amps.of(80.0);
    public static final LinearVelocity SPEED_AT_12_VOLTS = MetersPerSecond.of(5.12064);
    public static final MomentOfInertia STEER_INERTIA = KilogramSquareMeters.of(0.01);
    public static final MomentOfInertia DRIVE_INERTIA = KilogramSquareMeters.of(0.01);
    public static final Voltage STEER_FRICTION_VOLTAGE = Volts.of(0.2);
    public static final Voltage DRIVE_FRICTION_VOLTAGE = Volts.of(0.2);

    public static final SwerveModuleConstantsFactory<TalonFXConfiguration, TalonFXConfiguration, CANcoderConfiguration>
        CONSTANT_CREATOR =
            new SwerveModuleConstantsFactory<TalonFXConfiguration, TalonFXConfiguration, CANcoderConfiguration>()
                .withDriveMotorGearRatio(DRIVE_GEAR_RATIO)
                .withSteerMotorGearRatio(STEER_GEAR_RATIO)
                .withCouplingGearRatio(COUPLE_RATIO)
                .withWheelRadius(WHEEL_RADIUS)
                .withSteerMotorGains(STEER_GAINS)
                .withDriveMotorGains(DRIVE_GAINS)
                .withSteerMotorClosedLoopOutput(ClosedLoopOutputType.Voltage)
                .withDriveMotorClosedLoopOutput(ClosedLoopOutputType.Voltage)
                .withSlipCurrent(SLIP_CURRENT)
                .withSpeedAt12Volts(SPEED_AT_12_VOLTS)
                .withDriveMotorType(DriveMotorArrangement.TalonFX_Integrated)
                .withSteerMotorType(SteerMotorArrangement.TalonFX_Integrated)
                .withFeedbackSource(SteerFeedbackType.FusedCANcoder)
                .withDriveMotorInitialConfigs(DRIVE_INITIAL_CONFIGS)
                .withSteerMotorInitialConfigs(STEER_INITIAL_CONFIGS)
                .withEncoderInitialConfigs(CANCODER_INITIAL_CONFIGS)
                .withSteerInertia(STEER_INERTIA)
                .withDriveInertia(DRIVE_INERTIA)
                .withSteerFrictionVoltage(STEER_FRICTION_VOLTAGE)
                .withDriveFrictionVoltage(DRIVE_FRICTION_VOLTAGE);

    public static final SwerveDrivetrainConstants DRIVETRAIN_CONSTANTS =
        new SwerveDrivetrainConstants()
            .withCANBusName(CAN_BUS.getName())
            .withPigeon2Id(PIGEON_ID)
            .withPigeon2Configs(PIGEON_CONFIGS);

    /**
     * One physical swerve module from the 2026 chassis.
     *
     * <p>The record keeps electrical identity, measured steering offset, motor inversions, and
     * module location together so the CTRE factory cannot accidentally mix constants from different
     * corners.
     */
    public record ModuleConfig(
        int driveMotorId,
        int steerMotorId,
        int cancoderId,
        double angleOffsetRotations,
        boolean driveMotorInverted,
        boolean steerMotorInverted,
        boolean cancoderInverted,
        double xMeters,
        double yMeters) {}

    // Mean of suggested_rot in laser-aligned captures 3 and 4 (2026-12-20, 69fbaac).
    public static final ModuleConfig FRONT_LEFT = new ModuleConfig(
        11, 12, 21, -0.471130371094, false, false, false,
        WHEEL_BASE_METERS / 2.0, TRACK_WIDTH_METERS / 2.0);
    public static final ModuleConfig FRONT_RIGHT = new ModuleConfig(
        13, 14, 23, -0.497979736328, true, false, false,
        WHEEL_BASE_METERS / 2.0, -TRACK_WIDTH_METERS / 2.0);
    public static final ModuleConfig BACK_LEFT = new ModuleConfig(
        15, 16, 25, 0.005737304688, false, false, false,
        -WHEEL_BASE_METERS / 2.0, TRACK_WIDTH_METERS / 2.0);
    public static final ModuleConfig BACK_RIGHT = new ModuleConfig(
        17, 18, 27, 0.000488281250, true, false, false,
        -WHEEL_BASE_METERS / 2.0, -TRACK_WIDTH_METERS / 2.0);

    /**
     * Default teleop drive request. It is open-loop voltage for a forgiving first bring-up on the
     * 2026 chassis. Precise trajectory control uses separate robot-speed requests in
     * {@code DriveSubsystem}.
     */
    public static final SwerveRequest.FieldCentric FIELD_CENTRIC_REQUEST =
        new SwerveRequest.FieldCentric()
            .withDeadband(MAX_SPEED_METERS_PER_SECOND * DRIVE_DEADBAND_RATIO)
            .withRotationalDeadband(MAX_ANGULAR_RATE_RADIANS_PER_SECOND * ROTATION_DEADBAND_RATIO)
            .withDriveRequestType(DriveRequestType.OpenLoopVoltage);
  }

  public static final class StaticCalibrationConstants {
    private StaticCalibrationConstants() {}
    public static final String TABLE = "Team999/StaticCamera";
    public static final String LOG = "Calibration/StaticCamera/";
    public static final int FRAMES = 30;
    public static final double CAPTURE_SECONDS = 3.0;
    public static final double PANEL_SECONDS = 0.10;
    public static final double LIVE_SECONDS = 0.5;
    public static final int PART_LENGTH = 12000;
    public static final int MAX_REQUEST_LENGTH = 24000;
    public static final int MAX_NAME_LENGTH = 96;
    // Initial survey guesses ONLY. Never connected to the drivetrain or vision estimator.
    public static final String[] LABELS = {"Rear left", "Rear right", "Left rail", "Right rail"};
    public static final double PITCH_DEG = -18.0;
    public static final double[] YAW_DEG = {162.0, -162.0, 108.0, -108.0};
    public static final double[][] APPROX_XY_METERS = {
        {-SwerveConstants.WHEEL_BASE_METERS / 2, SwerveConstants.TRACK_WIDTH_METERS / 2},
        {-SwerveConstants.WHEEL_BASE_METERS / 2, -SwerveConstants.TRACK_WIDTH_METERS / 2},
        {0, SwerveConstants.FRAME_WIDTH_METERS / 2}, {0, -SwerveConstants.FRAME_WIDTH_METERS / 2}
    };
  }

  public static final class VisionConstants {
    private VisionConstants() {}

    // Survey expanded December 28. The tag planes define the localization map.
    public static final String APRILTAG_LAYOUT_RESOURCE = "apriltags/practice-field.json";
    public static final double FIELD_LENGTH_METERS = 7.5;
    public static final double FIELD_WIDTH_METERS = 5.0;
    public static final double TAG_SIZE_METERS = 0.1651;

    // Legacy board-based auto tests retain their original geometry, independent of the new survey.
    public static final double TAG_BOARD_X_METERS = 6.0;

    /** Run manual driving and camera position checks without the wheel and trajectory experiments. */
    public static final boolean LOCALIZATION_TRIAL = true;
    public static final double POSITION_DISPLAY_PERIOD_SECONDS = 0.2;

    /** Stage 1 diagnostics only. Keep enough wheel history to bracket the oldest fresh frame. */
    public static final double COMPARISON_MOTION_HISTORY_SECONDS = 0.5;
    public static final long CPU_SAMPLE_PERIOD_MS = 1000;
    public static final String COMPARISON_LOG = "Vision/Stage1/";

    /** Experimental camera-health displays and logs only. Never used by the pose estimator. */
    public static final class Health {
      private Health() {}
      public static final double PEER_SPREAD_METERS = 0.050;
      public static final double WARNING_METERS = 0.050;
      public static final double UNRELIABLE_METERS = 0.100;
      public static final double SEVERE_METERS = 0.200;
      public static final double WARNING_SECONDS = 0.5;
      public static final double UNRELIABLE_SECONDS = 1.0;
      public static final double SEVERE_SECONDS = 0.25;
      public static final double INSPECT_SECONDS = 3.0;
      public static final double RECOVERY_SECONDS = 1.0;
      public static final int NORMAL_SAMPLES = 10;
      public static final int SEVERE_SAMPLES = 5;
      public static final double REQUIRED_FRACTION = 0.80;
      public static final double ANGLE_DEGREES = 3.0;
      public static final double ANGLE_SECONDS = 1.0;

      // Healthy MultiTag minus Pigeon offsets by camera suffix. No measured offsets yet.
      public record Baseline(double yawDeg, double pitchDeg, double rollDeg) {}
      public static final java.util.Map<String, Baseline> BASELINES = java.util.Map.of();
    }

    /**
     * Stable log slots for two Orange Pis.
     * Replace each row with measuredCamera(name, xM, yM, zM, rollDeg, pitchDeg, yawDeg).
     * The origin is the chassis center at floor level. +X forward, +Y left, +Z up.
     * An empty mount creates no PhotonCamera in either hardware or simulation.
     */
    public record CameraConfig(String name, Optional<Transform3d> mount) {}

    // Provisional trial mounts. Slots 0, 1 and 3 use the two 0° placements (7 and 8).
    // Slot 2 only saw tags at 180°. Its X assumes the measured corner was rear left.
    // Placement 9 was held out for validation. Camera 02 uses PhotonVision's rotated image.
    public static final List<CameraConfig> CAMERAS = List.of(
        measuredCamera("Arducam_OV9281-999-03", -0.295845, 0.231323, 0.119183,
            0.7223, -18.8215, 160.4751),
        measuredCamera("Arducam_OV9281-999-02", -0.325061, -0.380533, 0.124133,
            0.2198, -18.5792, -163.6367),
        measuredCamera("Arducam_OV9782_USB_10", 0.03789, 0.32925, 0.16019,
            0.7888, -25.15, 106.86),
        measuredCamera("Arducam_OV9281-999-01", 0.101837, -0.297431, 0.102599,
            0.5841, -25.7471, -108.5294));

    public static CameraConfig measuredCamera(String name, double xM, double yM, double zM,
        double rollDeg, double pitchDeg, double yawDeg) {
      return new CameraConfig(name, Optional.of(new Transform3d(
          new Translation3d(xM, yM, zM),
          new Rotation3d(Math.toRadians(rollDeg), Math.toRadians(pitchDeg), Math.toRadians(yawDeg)))));
    }

    public static Optional<Transform3d> cameraMount(int index) {
      return index >= 0 && index < CAMERAS.size() ? CAMERAS.get(index).mount() : Optional.empty();
    }

    /**
     * Vision rejection gates. These should be tuned from AdvantageKit logs after the cameras are
     * mounted and calibrated.
     *
     * <p>Idea traceability:
     *
     * <p>- 6328/Northstar: reject poses that are physically impossible before they touch the drive
     * estimator.
     *
     * <p>- 3467/5687-style estimator review: log explicit rejection reasons so every discarded
     * frame can be explained later.
     *
     * <p>- 125 and other conservative single-tag systems: keep single-tag translation if it is
     * clean, but do not trust it for heading.
     */
    public static final double MAX_ACCEPTED_Z_METERS = 0.25;
    public static final double FIELD_BORDER_MARGIN_METERS = 0.50;
    public static final double MAX_SINGLE_TAG_AMBIGUITY = 0.20;
    public static final double MAX_AVERAGE_TAG_DISTANCE_METERS = 5.0;

    /**
     * Covariance baselines at 1 m / 1 tag. Effective XY std-dev = baseline * dist^2 / tagCount^2 *
     * cameraFactor. Theta uses its independent angular factor. Single-tag heading is never trusted
     * (theta = +Infinity in {@code Vision}).
     *
     * <p>Idea traceability: 6328/Northstar adaptive covariance shape. Tune these from AdvantageKit logs
     * after the cameras are mounted and calibrated; they are starting points, not measured values.
     */
    public static final double LINEAR_STD_DEV_BASELINE = 0.06;
    public static final double ANGULAR_STD_DEV_BASELINE = 0.08;

    // Same slot order as CAMERAS. Start all four new cameras at equal trust.
    public static final double[] CAMERA_STD_DEV_FACTORS = {1.0, 1.0, 1.0, 1.0};
    public static final double[] CAMERA_ANGULAR_STD_DEV_FACTORS = {1.0, 1.0, 1.0, 1.0};
    public static final boolean[] CAMERA_ROTATION_TRUST_ENABLED = {true, true, true, true};

    /**
     * Camera theta is retained for disabled/manual pose seeding but withheld from the running
     * estimator. The 2026-08-31 c75a trajectory accumulated a 2.71 degree fused-yaw change beyond
     * integrated measured omega, primarily during final deceleration. The gyro therefore owns
     * heading whenever the robot is enabled; accepted camera XY continues to fuse normally.
     */
    public static final boolean FUSE_VISION_ROTATION_WHILE_ENABLED = false;

    /** Number of accepted MultiTag poses frozen by the disabled camera-jitter capture. */
    public static final int CAMERA_JITTER_CAPTURE_SAMPLES = 100;

    /*
     * Anisotropic covariance model (5940-style, 2026-07-16 survey): sigma = COEFF * distance^EXP,
     * fitted separately parallel and perpendicular to the camera->tag ray, and separately for
     * single-tag vs multi-tag solves. A camera measures bearing (perpendicular) better than range
     * (parallel), so PARALLEL > PERP.
     *
     * PROVISIONAL VALUES -- not measured. Chosen so that at 2 m they land near the validated isotropic
     * model (single-tag xy at 2 m: 0.06*4 = 0.24; multi-tag: 0.06). Fit the real coefficients from
     * robot logs using the procedure in VISION_AND_TRAJECTORY_TEST_PLAN.md stage R2 before trusting
     * this model on the robot. Per AGENTS.md: provisional values are marked, never silently guessed.
     */
    public static final double ANISO_SINGLE_TAG_PARALLEL_COEFF = 0.060;
    public static final double ANISO_SINGLE_TAG_PARALLEL_EXP = 2.0;
    public static final double ANISO_SINGLE_TAG_PERP_COEFF = 0.030;
    public static final double ANISO_SINGLE_TAG_PERP_EXP = 2.0;
    public static final double ANISO_MULTI_TAG_PARALLEL_COEFF = 0.015;
    public static final double ANISO_MULTI_TAG_PARALLEL_EXP = 2.0;
    public static final double ANISO_MULTI_TAG_PERP_COEFF = 0.0075;
    public static final double ANISO_MULTI_TAG_PERP_EXP = 2.0;

    /**
     * Seconds at the start of autonomous during which vision is ignored, protecting the known auto
     * start pose from a bad first frame. Idea: 6328 {@code autoIgnoreTimeSecs}.
     */
    public static final double AUTO_VISION_IGNORE_SECONDS = 0.3;

    /**
     * Max age of a single-target bearing before {@code Vision.getTargetX} treats it as stale and returns
     * empty. Cameras publish slower than the robot loop, so on no-frame loops the last bearing lingers;
     * a future boresight loop must not servo on it. Roughly a few camera frames at ~30-50 fps.
     */
    public static final double TARGET_OBSERVATION_MAX_STALENESS_SECONDS = 0.25;

    /** Maximum age of a MultiTag pose eligible for the manual camera-pose seed action. */
    public static final double VISION_SEED_MAX_STALENESS_SECONDS = 0.25;

    /**
     * Fixed "quarantine" after a pose reset during which ALL vision is suppressed, on top of the
     * per-frame timestamp check. The sim log (2026-07-01) showed queued/sim-delayed frames whose
     * timestamp slipped just past the reset time still getting fused and bouncing the pose back; a short
     * time-based window catches those. ~camera latency + margin.
     */
    public static final double RESET_QUARANTINE_SECONDS = 0.35;

    /**
     * Simulated-camera model for {@code VisionIOPhotonVisionSim}, approximating the Arducam OV9782
     * (1280x800 global shutter, low-distortion M12 lens, USB2 UVC). These let the PhotonVision simulator
     * produce frames that behave like the real sensor (resolution, FOV, frame rate, latency, pixel
     * noise) rather than a perfect camera. Idea: 3467 configures real SimCameraProperties.
     */
    public static final int SIM_CAMERA_WIDTH_PX = 1280;
    public static final int SIM_CAMERA_HEIGHT_PX = 800;
    public static final double SIM_CAMERA_DIAGONAL_FOV_DEGREES = 84.0;
    public static final double SIM_CAMERA_AVG_PX_ERROR = 0.25;
    public static final double SIM_CAMERA_PX_ERROR_STD_DEV = 0.08;
    public static final double SIM_CAMERA_FPS = 50.0;
    public static final double SIM_CAMERA_AVG_LATENCY_MS = 30.0;
    public static final double SIM_CAMERA_LATENCY_STD_DEV_MS = 8.0;

    // Compile the survey into robot and sim. A missing laptop/deploy JSON cannot prevent startup.
    // VisionFieldTest compares every pose against the exact PhotonVision import file.
    public static final AprilTagFieldLayout CUSTOM_FIELD_LAYOUT = new AprilTagFieldLayout(
        List.of(
            tag(17, 7.5, 4.158, 0.305, 180),
            tag(18, 1.437, 0.0, 0.92, 90),
            tag(19, 7.5, 0.989, 0.686, 180),
            tag(20, 7.5, 0.633, 0.687, 180),
            tag(21, 4.638, 5.0, 1.222, -90),
            tag(24, 5.0, 5.0, 1.222, -90),
            tag(25, 1.99, 5.0, 0.947, -90),
            tag(26, 2.3456, 5.0, 0.947, -90),
            tag(27, 1.789, 0.0, 0.92, 90),
            tag(28, 7.5, 3.746, 0.305, 180),
            tag(29, 0.0, 3.021, 0.556, 0),
            tag(30, 0.0, 3.453, 0.556, 0),
            tag(31, 4.0, 0.0, 0.54, 90),
            tag(32, 3.5682, 0.0, 0.54, 90)),
        FIELD_LENGTH_METERS,
        FIELD_WIDTH_METERS);

    private static AprilTag tag(int id, double x, double y, double z, double yawDegrees) {
      return new AprilTag(id, new Pose3d(x, y, z, new Rotation3d(0, 0, Math.toRadians(yawDegrees))));
    }
  }

  /** Practice field, center coordinates. Only the opt-in camera sweep uses these values. */
  public static final class TurnSweepConstants {
    public static final String NAME = "Camera turn sweep";
    public static final double START_X = 1.069, START_Y = 1.0865, START_YAW_DEG = -28.77;
    public static final double START_RADIUS_M = 0.25, START_ANGLE_TOLERANCE_DEG = 10;
    public static final double NEAR_X = 2.5, FAR_X = 4.9, LANE_Y = 2.5;
    public static final double SPEED_MPS = 0.55, HALF_ANGLE_DEG = 30, SETUP_DPS = 30;
    public static final double PAUSE_S = 0.60, START_PAUSE_S = 1.0;
    public static final double CORRIDOR_M = 0.45, MAX_TRACKING_ERROR_DEG = 60;
    // Rate, additional whole turns. Leave a sustained constant-rate interval at high speed.
    public record Sweep(int degreesPerSecond, int extraTurns) {}
    public static final List<Sweep> PASSES = List.of(
        new Sweep(15, 0), new Sweep(30, 0), new Sweep(45, 0), new Sweep(20, 0),
        new Sweep(60, 0), new Sweep(25, 0), new Sweep(35, 0), new Sweep(90, 0),
        new Sweep(120, 1), new Sweep(180, 1), new Sweep(240, 2),
        new Sweep(300, 2), new Sweep(360, 2));
  }

  public static final class AutoConstants {
    private AutoConstants() {}

    /**
     * Conservative constraints for early path testing on the 2025 chassis.
     *
     * <p>Idea traceability: use PathPlanner for the coarse move, then hand off to
     * {@code DriveToPosePrecisionCommand} for the final tolerance/settle behavior. This mirrors the
     * "trajectory gets you close, local controller finishes the job" pattern seen in strong
     * autonomous stacks from teams such as 2910, 254, and 1678.
     */
    public static final PathConstraints CAUTIOUS_CONSTRAINTS =
        new PathConstraints(1.6, 1.2, Math.toRadians(120.0), Math.toRadians(180.0));
    /**
     * Second-stage constraints for the measured practice-space holonomic tests. The continuous-path
     * geometry passed its 0.8 m/s baseline without intermediate settling, so the main route can now
     * run at a more representative speed. The final PathPlanner goal speed remains lower so the
     * established DriveToPose handoff is changed independently from the cruise profile.
     */
    public static final PathConstraints HOLONOMIC_TEST_CONSTRAINTS =
        new PathConstraints(1.2, 1.2, Math.toRadians(60.0), Math.toRadians(120.0));

    /**
     * Optional BLine v0.9.2 experiment (2638's 2056/2910-style geometric transit).
     * Provisional chassis-specific gains, not a claim of better precision. Its final
     * placement still belongs to the existing DriveToPose controller. The 0.60 m/s
     * corner cap compensates for polylines having no automatic spline turn planning.
     */
    public static final double BLINE_TRANSLATION_KP = 5.0;
    public static final double BLINE_ROTATION_KP = 7.0;
    public static final double BLINE_CROSS_TRACK_KP = 2.0;
    public static final double BLINE_INTERMEDIATE_HANDOFF_RADIUS_METERS = 0.10;
    public static final double BLINE_CORNER_MAX_SPEED_METERS_PER_SECOND = 0.60;
    public static final double BLINE_TRAVEL_TIMEOUT_SECONDS = 8.0;

    // Current-start practice-space geometry. +Y is robot-left while the squared robot faces field +X.
    // The lateral area begins 1.50 m ahead of the start and extends 0.75 m left. The diagonal target
    // advances another 0.75 m while staying in that lane. With a measured start near x=2.2, the final
    // robot center remains roughly 1.55 m from the x=6.0 tag plane, so both front cameras retain view.
    public static final double HOLONOMIC_ENTRY_FORWARD_METERS = 1.50;
    public static final double HOLONOMIC_LEFT_SHIFT_METERS = 0.75;
    public static final double HOLONOMIC_DIAGONAL_FORWARD_METERS = 0.75;
    public static final double HOLONOMIC_CAMERA_FACING_END_YAW_DEGREES = -20.0;
    // Round the forward-to-lateral corner inside the known free-space envelope. This removes the
    // zero-speed restart between separately generated PathPlanner segments without cutting outside
    // the tested +X/+Y route bounds.
    public static final double HOLONOMIC_CORNER_RADIUS_METERS = 0.30;
    // The continuous PathPlanner route is intentionally interrupted near its final destination so
    // DriveToPose owns the last leg. A nonzero planned end speed prevents PathPlanner from braking
    // toward an endpoint that it will not actually reach. The arming distance prevents the
    // out-and-return route (whose final target is also its start) from handing off immediately.
    public static final double HOLONOMIC_FINAL_HANDOFF_DISTANCE_METERS = 0.55;
    // H2 was still 9.4 cm beyond its final X while 11.7 cm short of final Y when the 0.55 m
    // radial handoff fired in log 4df4. Keep PathPlanner in control farther through the lateral
    // leg so it can unwind its own corner-tracking error before precision pose control takes over.
    public static final double HOLONOMIC_FORWARD_THEN_LEFT_HANDOFF_DISTANCE_METERS = 0.30;
    // A changing-direction path may enter the radial handoff band while it is still cutting the
    // corner. Require the measured robot to be close to the final straight and moving generally
    // along that straight before interrupting PathPlanner. Near-zero speed is accepted because
    // direction is not meaningful after PathPlanner has nearly stopped.
    public static final double HOLONOMIC_FINAL_APPROACH_MAX_CROSS_TRACK_ERROR_METERS = 0.05;
    public static final double HOLONOMIC_FINAL_APPROACH_DIRECTION_MIN_SPEED_METERS_PER_SECOND = 0.10;
    public static final double HOLONOMIC_FINAL_APPROACH_MIN_ALIGNMENT_COSINE =
        Math.cos(Math.toRadians(30.0));
    public static final double HOLONOMIC_FINAL_HANDOFF_ARM_DISTANCE_METERS = 1.00;
    public static final double HOLONOMIC_FINAL_HANDOFF_END_SPEED_METERS_PER_SECOND = 0.80;
    // Returning to the saved start is the only test whose final straight ends on the noisier,
    // long-range side of the tag board. The d2a8 run entered the final controller above 1.1 m/s and
    // repeatedly escaped its zero hold on measured speed. Keep the rest of the route at 1.2 m/s, but
    // cap only the final return segment so DriveToPose receives a lower-energy handoff.
    public static final PathConstraints HOLONOMIC_RETURN_APPROACH_CONSTRAINTS =
        new PathConstraints(0.70, 1.2, Math.toRadians(60.0), Math.toRadians(120.0));
    public static final double HOLONOMIC_RETURN_HANDOFF_END_SPEED_METERS_PER_SECOND = 0.70;

    // Generated-target safety envelope. This leaves at least 1.10 m from robot center to the tag
    // board and at least 0.40 m from either field side. These are software backstops, not permission
    // to omit the human obstacle/clearance check before enabling.
    public static final double HOLONOMIC_MIN_TARGET_X_METERS = 0.40;
    public static final double HOLONOMIC_MIN_TARGET_Y_METERS = 0.40;
    // Preserve the original 4 m board-test width when changing the localization map.
    public static final double HOLONOMIC_MAX_TARGET_Y_METERS = 4.0 - 0.40;
    public static final double HOLONOMIC_MIN_BOARD_CLEARANCE_FROM_ROBOT_CENTER_METERS = 1.10;
    // Straight PathPlanner test geometry. The path is generated at autonomous initialization from a
    // fresh MultiTag translation instead of resetting to the old fixed x=1.5 start. The broad start
    // box includes the measured robot-center pose near x=2.25 (camera x was 2.399) while rejecting
    // an unseeded origin or a pose already too close to the spatial handoff.
    public static final double VISION_TEST_COARSE_END_X_METERS = 3.6;
    public static final double VISION_TEST_HANDOFF_X_METERS = 3.3;
    // The spatial variant intentionally interrupts the coarse path before its endpoint. Keeping a
    // nonzero goal-end speed prevents PathPlanner from braking for that unused endpoint before the
    // precision controller takes over. cb20 measured a clean handoff near this cruise speed with
    // 0.905 m still available for the precision controller to stop. Coarse-only and sequential
    // variants continue to request zero end speed.
    public static final double VISION_TEST_SPATIAL_HANDOFF_END_SPEED_METERS_PER_SECOND = 1.4;
    public static final double VISION_TEST_START_MIN_X_METERS = 1.2;
    public static final double VISION_TEST_START_MAX_X_METERS = 2.6;
    public static final double VISION_TEST_START_MIN_Y_METERS = 1.5;
    public static final double VISION_TEST_START_MAX_Y_METERS = 2.5;
    public static final double VISION_TEST_START_MAX_ABS_YAW_DEGREES = 15.0;
    // 0.04 m: the 2026-07-01 sim log showed runs landing at ~0.027 m but timing out because they couldn't
    // HOLD the tighter 0.03 m window for the settle time. Re-validate from a fresh log after the reset fix.
    public static final double PRECISION_TRANSLATION_TOLERANCE_METERS = 0.04;
    // H5 backward return stopped short within the default 4 cm estimated window. The 31ea/62ff
    // stationary pair measures the 1 m X move within 4 mm for both cameras; test tighter return
    // accuracy without changing gains or other routes. Physical endpoint validation is still needed.
    public static final double HOLONOMIC_RETURN_TRANSLATION_TOLERANCE_METERS = 0.02;
    // Terminal heading is selected per precision command. PRECISE remains the default for tag-board
    // alignment; RELAXED is available when heading is not the primary objective (for example, the
    // current-position straight-distance calibration autos).
    public static final double PRECISION_ROTATION_TOLERANCE_DEGREES = 1.5;
    public static final double RELAXED_ROTATION_TOLERANCE_DEGREES = 1.8;
    // Once pose and velocity both qualify, retain only a short multi-loop confirmation. The
    // ef00a32a run latched cleanly once, so the previous 0.15 s hold added command lifetime without
    // improving its final result. At 50 Hz, 0.05 s still spans multiple scheduler observations.
    public static final double PRECISION_SETTLE_SECONDS = 0.05;
    public static final double PRECISION_MAX_SPEED_METERS_PER_SECOND = 1.6;
    public static final double TELEOP_GOAL_MAX_SPEED_METERS_PER_SECOND =
        SwerveConstants.MAX_SPEED_METERS_PER_SECOND;
    public static final double TELEOP_GOAL_MAX_OMEGA_RADIANS_PER_SECOND =
        SwerveConstants.MAX_ANGULAR_RATE_RADIANS_PER_SECOND;
    public static final int TELEOP_GOAL_DEFAULT_PERCENT = 25;
    public static final String TELEOP_GOAL_TABLE = "Team999/TeleopGoal";
    public static final double PRECISION_MAX_OMEGA_RADIANS_PER_SECOND = Math.toRadians(180.0);

    /**
     * Motion-profile + gains for the precision final-pose controller.
     *
     * <p>Idea traceability: 1768 Nashoba's {@code driveToPose} uses profiled PID on x/y/theta (the
     * trapezoid profile decelerates to zero velocity exactly at the goal, which is the key behavior
     * 6328's {@code DriveToPose} achieves with an explicit profile + feedforward fade). 6328 defaults
     * are ~1 cm / 1 deg tolerance; we start a touch looser and tune from logs.
     */
    public static final double PRECISION_MAX_ACCEL_METERS_PER_SECOND_SQUARED = 2.5;
    public static final double PRECISION_MAX_ANGULAR_ACCEL_RAD_PER_SECOND_SQUARED = Math.toRadians(360.0);
    // ProfiledPIDController advances by this fixed period per calculate() call. Real-robot logs can
    // exceed the nominal scheduler period while PhotonVision/AdvantageKit work is processed, so the
    // precision command explicitly catches the profile clock up to elapsed wall time.
    public static final double PRECISION_PROFILE_PERIOD_SECONDS = 0.020;
    // Five steps cover a 100 ms loop stall without allowing an arbitrarily old iteration to jump the
    // entire profile in one execution.
    public static final int PRECISION_MAX_PROFILE_STEPS_PER_EXECUTE = 5;
    public static final double PRECISION_DRIVE_KP = 3.2;
    public static final double PRECISION_DRIVE_KD = 0.0;
    public static final double PRECISION_THETA_KP = 4.5;
    public static final double PRECISION_THETA_KD = 0.0;

    /**
     * Fade the translation profile's velocity feedforward as measured distance closes. The 2026-08-20
     * logs showed the profile still contributing 0.61-0.76 m/s when the robot crossed the target,
     * which kept the net request forward for another 0.12-0.16 seconds. Pose feedback is deliberately
     * not faded, so it can brake or reverse immediately when the measured robot gets ahead of the
     * internal profile.
     */
    public static final double PRECISION_TRANSLATION_FF_MIN_RADIUS_METERS =
        PRECISION_TRANSLATION_TOLERANCE_METERS;
    public static final double PRECISION_TRANSLATION_FF_MAX_RADIUS_METERS = 0.35;

    /**
     * Near-target velocity damping derived from the first feedforward-fade robot log. The translation
     * term ramps in as feedforward fades, so it does not reduce the full-speed cruise. At 0.10 m in
     * that log, measured vx was 0.57 m/s while the undamped request was still +0.13 m/s; a provisional
     * 0.45 damping gain would have requested approximately -0.07 m/s and started braking sooner.
     */
    public static final double PRECISION_TRANSLATION_VELOCITY_DAMPING = 0.45;
    // The e974 spatial-handoff run reached the 4 cm translation window quickly, but its heading
    // continued oscillating to 3.46 deg at up to 27.48 deg/s. The settling hold consequently
    // released once and added about 0.7 s of visible correction. Double only the gyro-rate damping
    // for the next controlled A/B run; leave theta Kp, yaw tolerances, and angular constraints fixed.
    public static final double PRECISION_ROTATION_VELOCITY_DAMPING = 0.70;

    /** Settle is permitted only when both pose and chassis motion are inside these limits. */
    public static final double PRECISION_SETTLE_MAX_TRANSLATION_SPEED_METERS_PER_SECOND = 0.12;
    public static final double PRECISION_SETTLE_MAX_ROTATION_SPEED_DEGREES_PER_SECOND = 8.0;
    // When the final controller inherits a substantial heading correction or turn rate,
    // hold entry can begin while braking, but 6e71 H4 finished at 3.5 deg/s and then
    // rotated another ~6 degrees. Require this stricter calm check only for rotating
    // final approaches; H3/H5 straight final approaches keep the proven finish behavior.
    public static final double PRECISION_FINISH_MAX_ROTATION_SPEED_DEGREES_PER_SECOND = 1.5;
    public static final double PRECISION_FINISH_MAX_MODULE_SPEED_METERS_PER_SECOND = 0.05;
    // Once the zero-velocity settling hold starts, do not release it for ordinary velocity or pose
    // noise. Resume active correction only if pose or measured motion leaves these wider safety
    // envelopes. The velocity limits are 1.5x the entry limits; 0b06 showed that ignoring renewed
    // motion let the command finish at 19 deg/s even though it initially qualified below 8 deg/s.
    public static final double PRECISION_SETTLE_ESCAPE_TRANSLATION_METERS = 0.06;
    public static final double PRECISION_SETTLE_ESCAPE_ROTATION_DEGREES = 2.5;
    public static final double
        PRECISION_SETTLE_ESCAPE_MAX_TRANSLATION_SPEED_METERS_PER_SECOND = 0.18;
    public static final double PRECISION_SETTLE_ESCAPE_MAX_ROTATION_SPEED_DEGREES_PER_SECOND = 12.0;
    // 83fd/5a1b/76a2 contain many 20..70 ms velocity excursions after zero hold, as well as
    // sustained motion. Keep braking during short excursions; resume correction after 80 ms
    // continuously outside a speed escape limit. Pose escape remains immediate.
    public static final double PRECISION_SETTLE_VELOCITY_ESCAPE_CONFIRM_SECONDS = 0.08;
    // Provisional: e707 held at 1.86 deg without correcting or qualifying. Ignore brief camera
    // fluctuations, but resume correction after sustained loss of tight pose qualification.
    public static final double PRECISION_SETTLE_POSE_REQUALIFICATION_SECONDS = 0.20;

    /**
     * Hard safety backstop: the precision command ends (unsuccessfully) after this long even if it never
     * settles, so a bad target / obstacle cannot hang the command forever. Idea: 1768 wraps trajectory
     * accuracy commands in {@code .withTimeout(totalTime + slack)}; the research flagged the absence of
     * any timeout in Codex's version as a real bug.
     */
    public static final double PRECISION_SAFETY_TIMEOUT_SECONDS = 4.0;
  }

  /**
   * Chassis-aiming configuration. Team 999 is NOT building a turret or game-piece mechanism in this
   * prototype -- the goal is to prove we can drive and orient the whole robot precisely toward a known
   * field point. The "goal" is a configurable virtual target so the same code serves a future shooting
   * game (aim a launcher) or a placing game (square up to a scoring location); only this point moves.
   *
   * <p>Idea traceability: 6995 {@code TurretS.aimAtFieldPose} / 1768 {@code ShootingUtil} compute an
   * aim heading as the angle from the robot to a field target; 6328 {@code LaunchCalculator} and 1768
   * add a velocity-compensated "future pose" lookahead for shoot-on-move. We keep the chassis-aim +
   * lookahead math (as a teaching artifact, fully logged) but attach no mechanism.
   */
  public static final class AimConstants {
    private AimConstants() {}

    /**
     * Virtual goal to aim at, in field coordinates. Placed beyond the two-tag board (tags are at x=6.0)
     * and centered between them. Move this one constant when the real target is known.
     */
    public static final Translation2d GOAL_POSITION = new Translation2d(7.5, 2.0);

    /**
     * Which robot face points at the goal. 0 deg = front (+x) faces the goal; set to 180 deg if the
     * scoring/launching side is the back of the robot.
     */
    public static final Rotation2d ROBOT_AIM_OFFSET = Rotation2d.kZero;

    // Heading controller for auto-facing the goal while driving (DriveAndAimCommand) and for the
    // stationary AimAtGoalCommand. Idea: 1768 joystickDriveAtAngle / 6995 setAngleFieldRelative.
    public static final double AIM_HEADING_KP = 5.0;
    public static final double AIM_HEADING_KD = 0.0;
    public static final double AIM_MAX_OMEGA_RAD_PER_SEC = Math.toRadians(360.0);
    public static final double AIM_MAX_ANGULAR_ACCEL_RAD_PER_SEC_SQUARED = Math.toRadians(720.0);
    public static final double AIM_TOLERANCE_DEGREES = 1.5;
    public static final double AIM_SETTLE_SECONDS = 0.2;
    public static final double AIM_SAFETY_TIMEOUT_SECONDS = 3.0;

    /**
     * Teaching model of projectile/lead time for the shoot-on-move lookahead. With a real shooter the
     * time-of-flight would come from a distance lookup map (6328/1768); here it is a simple
     * {@code base + perMeter*distance} so the convergence loop is meaningful and unit-testable. Set
     * SHOOT_ON_MOVE_ENABLED false to aim at the static goal (placing game) instead of leading it.
     */
    public static final boolean SHOOT_ON_MOVE_ENABLED = true;
    public static final int SHOOT_ON_MOVE_ITERATIONS = 15;
    public static final double SHOOT_ON_MOVE_BASE_TOF_SECONDS = 0.25;
    public static final double SHOOT_ON_MOVE_TOF_PER_METER = 0.08;
  }
}

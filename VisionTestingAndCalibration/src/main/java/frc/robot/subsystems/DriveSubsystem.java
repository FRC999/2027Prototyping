package frc.robot.subsystems;

import static edu.wpi.first.units.Units.DegreesPerSecond;
import static edu.wpi.first.units.Units.Meters;
import static edu.wpi.first.units.Units.RadiansPerSecond;
import static edu.wpi.first.units.Units.Rotations;
import static edu.wpi.first.units.Units.Second;
import static edu.wpi.first.units.Units.Volts;

import java.util.Optional;
import java.util.function.Supplier;

import com.ctre.phoenix6.SignalLogger;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.Utils;
import com.ctre.phoenix6.configs.CANcoderConfiguration;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.hardware.CANcoder;
import com.ctre.phoenix6.hardware.Pigeon2;
import com.ctre.phoenix6.hardware.TalonFX;
import frc.robot.trial.RepositionSteering;
import com.ctre.phoenix6.swerve.SwerveDrivetrain;
import com.ctre.phoenix6.swerve.SwerveModule.DriveRequestType;
import com.ctre.phoenix6.swerve.SwerveModuleConstants;
import com.ctre.phoenix6.swerve.SwerveRequest;
import com.pathplanner.lib.auto.AutoBuilder;
import com.pathplanner.lib.config.PIDConstants;
import com.pathplanner.lib.config.RobotConfig;
import com.pathplanner.lib.controllers.PPHolonomicDriveController;
import com.pathplanner.lib.util.PathPlannerLogging;

import edu.wpi.first.math.Matrix;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.numbers.N1;
import edu.wpi.first.math.numbers.N3;
import edu.wpi.first.units.measure.AngularVelocity;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Notifier;
import edu.wpi.first.wpilibj.RobotController;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Subsystem;
import edu.wpi.first.wpilibj2.command.sysid.SysIdRoutine;

import org.littletonrobotics.junction.Logger;

import frc.robot.Constants.AutoConstants;
import frc.robot.Constants.SwerveConstants;
import frc.robot.Constants.SwerveConstants.ModuleConfig;

/**
 * CTRE Phoenix 6 swerve drivetrain wrapper for the 2026 chassis.
 *
 * <p>This class intentionally extends CTRE's {@link SwerveDrivetrain} instead of building an
 * independent odometry/kinematics stack. That keeps hardware bring-up close to the vendor examples,
 * which is valuable for a prototype where the team needs to diagnose CAN, motor controller, and sim
 * behavior quickly.
 *
 * <p>Idea traceability:
 *
 * <p>- CTRE Phoenix 6 examples: module constants, sim update loop, SysId requests, and
 * {@code SwerveDrivetrain} inheritance are all CTRE-style.
 *
 * <p>- PathPlanner best practice: {@link AutoBuilder} is configured once here, close to the
 * drivetrain methods it needs: pose supplier, pose reset, current speeds, and robot-relative output.
 *
 * <p>- 6328/Northstar-style localization: timestamped vision observations are accepted through a
 * single {@link #addVisionMeasurement(Pose2d, double, Matrix)} entry point so every fused pose
 * measurement can be logged and audited upstream before reaching the estimator.
 */
public class DriveSubsystem extends SwerveDrivetrain<TalonFX, TalonFX, CANcoder> implements Subsystem {
  private static final double MODULE_STOPPED_SPEED_METERS_PER_SECOND = 0.02;
  private final Pigeon2 pigeon;
  private final StatusSignal<AngularVelocity> pigeonYawRateSignal;
  private final SwerveRequest.FieldCentric fieldCentric = SwerveConstants.FIELD_CENTRIC_REQUEST;
  private final SwerveRequest.RobotCentric robotCentric = new SwerveRequest.RobotCentric();
  // Keep the precision request separate from the generic robot-relative request. CTRE RobotCentric
  // defaults to OpenLoopVoltage; the six-run 2026-08-19 baseline showed that actual speed remained
  // 0.76-0.85 m/s after the profile had requested only 0.42-0.48 m/s near the target. Velocity mode
  // engages the configured TalonFX closed-loop drive gains without silently changing aiming or other
  // callers that still use driveRobotRelative().
  private final SwerveRequest.RobotCentric precisionRobotCentric =
      new SwerveRequest.RobotCentric().withDriveRequestType(DriveRequestType.Velocity);
  private PrecisionModuleAngleHoldRequest precisionAngleHold;
  private final double[] blineZeroForceFeedforwards = new double[4];
  private final SwerveRequest.ApplyRobotSpeeds pathApplyRobotSpeeds = new SwerveRequest.ApplyRobotSpeeds();
  private final SwerveRequest.SysIdSwerveTranslation translationCharacterization =
      new SwerveRequest.SysIdSwerveTranslation();
  private final SwerveRequest.SysIdSwerveSteerGains steerCharacterization =
      new SwerveRequest.SysIdSwerveSteerGains();
  private final SwerveRequest.SysIdSwerveRotation rotationCharacterization =
      new SwerveRequest.SysIdSwerveRotation();

  /*
   * SysId is wired directly into CTRE's swerve characterization requests. Keeping translation,
   * steering, and rotation separate follows CTRE's generated-project guidance and makes it possible
   * to characterize the 2026 chassis before trusting autonomous tuning.
   */
  private final SysIdRoutine sysIdTranslation = new SysIdRoutine(
      new SysIdRoutine.Config(null, Volts.of(4), null,
          state -> {
            precisionAngleHold = null;
            SignalLogger.writeString("SysIdTranslation_State", state.toString());
          }),
      new SysIdRoutine.Mechanism(volts -> setControl(translationCharacterization.withVolts(volts)), null, this));

  private final SysIdRoutine sysIdSteer = new SysIdRoutine(
      new SysIdRoutine.Config(null, Volts.of(7), null,
          state -> {
            precisionAngleHold = null;
            SignalLogger.writeString("SysIdSteer_State", state.toString());
          }),
      new SysIdRoutine.Mechanism(volts -> setControl(steerCharacterization.withVolts(volts)), null, this));

  private final SysIdRoutine sysIdRotation = new SysIdRoutine(
      new SysIdRoutine.Config(Volts.of(Math.PI / 6.0).per(Second), Volts.of(Math.PI), null,
          state -> {
            precisionAngleHold = null;
            SignalLogger.writeString("SysIdRotation_State", state.toString());
          }),
      new SysIdRoutine.Mechanism(
          output -> setControl(rotationCharacterization.withRotationalRate(output.in(Volts))), null, this));

  private SysIdRoutine selectedSysIdRoutine = sysIdTranslation;
  // FPGA time of the last pose reset. Vision uses this to discard in-flight camera frames captured
  // before the reset, which would otherwise yank the freshly-reset estimate back toward the old pose.
  private double lastResetTimeSeconds = 0.0;
  private Notifier simNotifier;
  private double lastSimTimeSeconds;

  /**
   * Builds the four CTRE module constants from the 2026 module map in {@link SwerveConstants}.
   *
   * <p>Idea traceability: this is intentionally boring and explicit. The 2026 chassis already has
   * known CAN IDs and offsets; hiding them behind loops or generated arrays would make pit-side
   * verification harder.
   */
  public static DriveSubsystem create() {
    return new DriveSubsystem(
        SwerveConstants.CONSTANT_CREATOR.createModuleConstants(
            SwerveConstants.FRONT_LEFT.steerMotorId(),
            SwerveConstants.FRONT_LEFT.driveMotorId(),
            SwerveConstants.FRONT_LEFT.cancoderId(),
            Rotations.of(SwerveConstants.FRONT_LEFT.angleOffsetRotations()),
            Meters.of(SwerveConstants.FRONT_LEFT.xMeters()),
            Meters.of(SwerveConstants.FRONT_LEFT.yMeters()),
            SwerveConstants.FRONT_LEFT.driveMotorInverted(),
            SwerveConstants.FRONT_LEFT.steerMotorInverted(),
            SwerveConstants.FRONT_LEFT.cancoderInverted()),
        SwerveConstants.CONSTANT_CREATOR.createModuleConstants(
            SwerveConstants.FRONT_RIGHT.steerMotorId(),
            SwerveConstants.FRONT_RIGHT.driveMotorId(),
            SwerveConstants.FRONT_RIGHT.cancoderId(),
            Rotations.of(SwerveConstants.FRONT_RIGHT.angleOffsetRotations()),
            Meters.of(SwerveConstants.FRONT_RIGHT.xMeters()),
            Meters.of(SwerveConstants.FRONT_RIGHT.yMeters()),
            SwerveConstants.FRONT_RIGHT.driveMotorInverted(),
            SwerveConstants.FRONT_RIGHT.steerMotorInverted(),
            SwerveConstants.FRONT_RIGHT.cancoderInverted()),
        SwerveConstants.CONSTANT_CREATOR.createModuleConstants(
            SwerveConstants.BACK_LEFT.steerMotorId(),
            SwerveConstants.BACK_LEFT.driveMotorId(),
            SwerveConstants.BACK_LEFT.cancoderId(),
            Rotations.of(SwerveConstants.BACK_LEFT.angleOffsetRotations()),
            Meters.of(SwerveConstants.BACK_LEFT.xMeters()),
            Meters.of(SwerveConstants.BACK_LEFT.yMeters()),
            SwerveConstants.BACK_LEFT.driveMotorInverted(),
            SwerveConstants.BACK_LEFT.steerMotorInverted(),
            SwerveConstants.BACK_LEFT.cancoderInverted()),
        SwerveConstants.CONSTANT_CREATOR.createModuleConstants(
            SwerveConstants.BACK_RIGHT.steerMotorId(),
            SwerveConstants.BACK_RIGHT.driveMotorId(),
            SwerveConstants.BACK_RIGHT.cancoderId(),
            Rotations.of(SwerveConstants.BACK_RIGHT.angleOffsetRotations()),
            Meters.of(SwerveConstants.BACK_RIGHT.xMeters()),
            Meters.of(SwerveConstants.BACK_RIGHT.yMeters()),
            SwerveConstants.BACK_RIGHT.driveMotorInverted(),
            SwerveConstants.BACK_RIGHT.steerMotorInverted(),
            SwerveConstants.BACK_RIGHT.cancoderInverted()));
  }

  @SafeVarargs
  private DriveSubsystem(
      SwerveModuleConstants<TalonFXConfiguration, TalonFXConfiguration, CANcoderConfiguration>... modules) {
    super(
        TalonFX::new,
        TalonFX::new,
        CANcoder::new,
        SwerveConstants.DRIVETRAIN_CONSTANTS,
        SwerveConstants.ODOMETRY_UPDATE_FREQUENCY_HZ,
        modules);
    pigeon = getPigeon2();
    // Use the refreshing getter once so the cached StatusSignal starts with a real status/value.
    // Subsequent control reads refresh the same object non-blockingly.
    pigeonYawRateSignal = pigeon.getAngularVelocityZWorld();
    pigeonYawRateSignal.setUpdateFrequency(
        SwerveConstants.PIGEON_YAW_RATE_UPDATE_FREQUENCY_HZ, 0.1);
    if (Utils.isSimulation()) {
      startSimThread();
    }
    configurePathPlanner();
  }

  /**
   * Connects PathPlanner's autonomous output to CTRE's {@code ApplyRobotSpeeds} request.
   *
   * <p>Idea traceability:
   *
   * <p>- PathPlanner/CTRE integration examples: use {@code AutoBuilder.configure} and pass CTRE's
   * force feedforwards into {@code withWheelForceFeedforwardsX/Y} instead of dropping them.
   *
   * <p>- Precision-handoff pattern from teams such as 2910/254/1678: PathPlanner is responsible for
   * getting near the target efficiently; {@code DriveToPosePrecisionCommand} can then finish inside
   * a smaller tolerance window.
   */
  private void configurePathPlanner() {
    try {
      RobotConfig config = RobotConfig.fromGUISettings();
      AutoBuilder.configure(
          this::getPose,
          this::resetPose,
          () -> getState().Speeds,
          (speeds, feedforwards) -> {
            precisionAngleHold = null;
            setControl(
              pathApplyRobotSpeeds
                  .withSpeeds(speeds)
                  .withWheelForceFeedforwardsX(feedforwards.robotRelativeForcesXNewtons())
                  .withWheelForceFeedforwardsY(feedforwards.robotRelativeForcesYNewtons()));
          },
          pathController(),
          config,
          () -> false,
          this);
      PathPlannerLogging.setLogCurrentPoseCallback(
          pose -> Logger.recordOutput("PathPlanner/CurrentPose", pose));
      PathPlannerLogging.setLogTargetPoseCallback(
          pose -> Logger.recordOutput("PathPlanner/TargetPose", pose));
      PathPlannerLogging.setLogActivePathCallback(
          poses ->
              Logger.recordOutput(
                  "PathPlanner/ActivePath", poses.toArray(Pose2d[]::new)));
    } catch (Exception ex) {
      DriverStation.reportWarning("PathPlanner AutoBuilder not configured: " + ex.getMessage(), false);
    }
  }

  /**
   * Applies an arbitrary CTRE request as a command. This keeps dashboard/test commands concise while
   * preserving CTRE's request-based control model.
   */
  public Command applyRequest(Supplier<SwerveRequest> requestSupplier) {
    return run(() -> {
      precisionAngleHold = null;
      setControl(requestSupplier.get());
    });
  }

  /**
   * Human-driver field-relative control.
   *
   * <p>Idea traceability: keep manual drive simple and explicit during vision bring-up. If the pose
   * estimate is wrong, the driver and logs should show that immediately rather than masking it with
   * extra driver-assist behavior.
   */
  public void driveFieldRelative(double xMetersPerSecond, double yMetersPerSecond, double omegaRadiansPerSecond) {
    precisionAngleHold = null;
    setControl(fieldCentric
        .withVelocityX(xMetersPerSecond)
        .withVelocityY(yMetersPerSecond)
        .withRotationalRate(omegaRadiansPerSecond));
  }

  /**
   * Robot-relative velocity control used by the precision final-pose command and stop logic.
   */
  public void driveRobotRelative(ChassisSpeeds speeds) {
    precisionAngleHold = null;
    setControl(robotCentric
        .withVelocityX(speeds.vxMetersPerSecond)
        .withVelocityY(speeds.vyMetersPerSecond)
        .withRotationalRate(speeds.omegaRadiansPerSecond));
  }

  /**
   * Robot-relative closed-loop velocity control used only by the final-pose controller.
   *
   * <p>This deliberately does not replace {@link #driveRobotRelative(ChassisSpeeds)} globally. It
   * makes the first post-baseline test a single-variable experiment: the motion profile, pose gains,
   * constraints, wheel radius, vision policy, and unrelated robot-relative commands remain unchanged.
   */
  public void driveRobotRelativeVelocity(ChassisSpeeds speeds) {
    precisionAngleHold = null;
    setControl(precisionRobotCentric
        .withVelocityX(speeds.vxMetersPerSecond)
        .withVelocityY(speeds.vyMetersPerSecond)
        .withRotationalRate(speeds.omegaRadiansPerSecond));
  }

  /**
   * BLine travel uses the same ApplyRobotSpeeds request family and motor mode as
   * PathPlanner (OpenLoopVoltage, verified in Phoenix 26.3.0's constructor).
   * Closed-loop Velocity remains the shared final controller's separate request.
   * BLine supplies no modeled wheel-force feedforward: explicitly
   * zero it so a previous PathPlanner run cannot leak its forces into this trial.
   * Log/compare that distinction; it is not a controller-only dynamics benchmark.
   */
  public void driveBLineRobotRelative(ChassisSpeeds speeds) {
    precisionAngleHold = null;
    setControl(pathApplyRobotSpeeds.withSpeeds(speeds)
        .withWheelForceFeedforwardsX(blineZeroForceFeedforwards)
        .withWheelForceFeedforwardsY(blineZeroForceFeedforwards));
  }

  /**
   * Stop drive velocity without finishing an old steering maneuver. Capture each measured angle
   * once per hold entry, then maintain it until correction resumes. This is not an X-lock brake.
   */
  public void holdPrecisionModuleAngles() {
    if (precisionAngleHold == null) {
      precisionAngleHold = new PrecisionModuleAngleHoldRequest(getState().ModuleStates);
    }
    setControl(precisionAngleHold);
  }

  public void stop() {
    // Command end() and route finallyDo() both stop. Do not restore the old RobotCentric
    // steering targets after a successful precision hold. Ordinary motion clears the snapshot.
    if (precisionAngleHold != null) {
      setControl(precisionAngleHold);
    } else {
      driveRobotRelative(new ChassisSpeeds());
    }
  }

  /** Unlike the precision controller's fallback, the trial interlock requires actual gyro data. */
  public boolean trialSensorsValid() {
    return trialSensorsValid(false);
  }

  private final RepositionSteering[] steeringLimits = {
      new RepositionSteering(), new RepositionSteering(), new RepositionSteering(), new RepositionSteering()
  };

  private boolean repositionSteerClear(TalonFX motor, int index) {
    var flags = motor.getFaultField();
    if (!motor.isConnected() || !flags.getStatus().isOK()
        || !(flags.getTimestamp().getLatency() < 1)) return false;
    int bits = flags.getValue();
    boolean confirmed = false;
    if (bits == 512) {
      var limit = motor.getFault_StatorCurrLimit();
      confirmed = limit.getStatus().isOK() && limit.getTimestamp().getLatency() < 1 && limit.getValue();
      Logger.recordOutput("Practice/SteerLimitId", motor.getDeviceID());
    }
    return steeringLimits[index].clear(bits, confirmed, edu.wpi.first.wpilibj.Timer.getFPGATimestamp());
  }

  public boolean trialSensorsValid(boolean repositionRunning) {
    return checkSensors(repositionRunning, false);
  }

  public boolean manualSensorsValid() {
    return checkSensors(false, true);
  }

  private boolean checkSensors(boolean repositionRunning, boolean manual) {
    manualLimitMask = 0;
    String fault = trialSensorFault(repositionRunning, manual);
    if (manual) Logger.recordOutput("Practice/StatorLimitCanIdMask", manualLimitMask);
    Logger.recordOutput("LocalizationHealth/SensorFault", fault);
    if (!fault.isEmpty()) Logger.recordOutput("LocalizationHealth/LastSensorFault", fault);
    return fault.isEmpty();
  }

  private boolean motorClear(TalonFX motor) {
    var flags = motor.getFaultField();
    if (!motor.isConnected()) return false;
    if (SteerCheck.clear(flags)) return true;
    // Only the desktop Phoenix 26.3.0 fixture: isolated bit 9 was verified against
    // getFault_StatorCurrLimit during simulated steering. Never waive any real fault.
    return edu.wpi.first.wpilibj.RobotBase.isSimulation()
        && flags.getStatus().isOK() && flags.getTimestamp().getLatency() < 1
        && flags.getValue() == 512 && motor.getFault_StatorCurrLimit().getValue();
  }

  // Only bit 9 reports ordinary stator current regulation. Leave the Talon's
  // configured current limit in control. A simultaneous fault still stops drive.
  private boolean manualMotorClear(TalonFX motor) {
    var flags = motor.getFaultField();
    if (!motor.isConnected() || !flags.getStatus().isOK()
        || !(flags.getTimestamp().getLatency() < 1)) return false;
    int bits = flags.getValue();
    if ((bits & 512) != 0) manualLimitMask |= 1 << motor.getDeviceID();
    return RepositionSteering.manualMotorClear(bits);
  }

  private int manualLimitMask;

  private String trialSensorFault(boolean repositionRunning, boolean manual) {
    var state = getState();
    pigeonYawRateSignal.refresh(false);
    double age = Utils.getCurrentTimeSeconds() - state.Timestamp;
    int index = 0;
    for (var m : getModules()) {
      var drive = m.getDriveMotor();
      var steer = m.getSteerMotor();
      var encoder = m.getEncoder();
      if (!(manual ? manualMotorClear(drive) : motorClear(drive)))
        return "DRIVE_" + drive.getDeviceID() + "_FAULTS_" + drive.getFaultField().getValue();
      if (!(manual ? manualMotorClear(steer)
          : repositionRunning ? repositionSteerClear(steer, index) : motorClear(steer)))
        return "STEER_" + steer.getDeviceID() + "_FAULTS_" + steer.getFaultField().getValue();
      index++;
      if (!encoder.isConnected() || !SteerCheck.clear(encoder.getFaultField()))
        return "ENCODER_" + encoder.getDeviceID();
    }
    Logger.recordOutput("LocalizationHealth/OdometryAge", age);
    Logger.recordOutput("LocalizationHealth/OdometryValid", isOdometryValid());
    Logger.recordOutput("LocalizationHealth/GyroAge", pigeonYawRateSignal.getTimestamp().getLatency());
    if (!isOdometryValid() || !(age >= 0 && age < .1)) return "ODOMETRY";
    if (!pigeonYawRateSignal.getStatus().isOK()
        || !(pigeonYawRateSignal.getTimestamp().getLatency() < .1)
        || !Double.isFinite(pigeonYawRateSignal.getValueAsDouble() + state.RawHeading.getRadians()
            + state.Speeds.omegaRadiansPerSecond)) return "GYRO";
    for (int i = 0; i < state.ModuleStates.length; i++) {
      if (!Double.isFinite(state.ModuleStates[i].speedMetersPerSecond
          + state.ModuleStates[i].angle.getRadians() + state.ModulePositions[i].distanceMeters
          + state.ModulePositions[i].angle.getRadians())) return "MODULE_" + i;
    }
    return "";
  }

  public static PPHolonomicDriveController pathController() {
    return new PPHolonomicDriveController(new PIDConstants(5.0, 0.0, 0.0), new PIDConstants(7.0, 0.0, 0.0));
  }

  public Pose2d getPose() {
    return getState().Pose;
  }

  /**
   * Heading the robot had at a given WPILib FPGA timestamp, sampled from CTRE's odometry pose-history
   * buffer (the same buffer {@code addVisionMeasurement} fuses against, so the trig-solve strategy and
   * the estimator agree about "where was I then"). Added 2026-07-16 for the trig-solve single-tag
   * strategy (idea: 6328 / PhotonVision {@code PNP_DISTANCE_TRIG_SOLVE} require heading-at-timestamp
   * via {@code addHeadingData}; CTRE's buffer already stores it, so we sample instead of duplicating).
   *
   * <p>The FPGA->Phoenix time-base conversion mirrors the vision consumer in {@code RobotContainer} --
   * same correctness requirement, same {@link Utils#fpgaToCurrentTime} fix.
   */
  public Optional<Rotation2d> sampleHeadingAt(double fpgaTimestampSeconds) {
    return samplePoseAt(Utils.fpgaToCurrentTime(fpgaTimestampSeconds)).map(Pose2d::getRotation);
  }

  /** Robot-relative chassis speeds from CTRE's state (used by aiming/precision feedforward seeding). */
  public ChassisSpeeds getRobotRelativeSpeeds() {
    return getState().Speeds;
  }

  /** Field-relative chassis speeds, for seeding profiled controllers and shoot-on-move lookahead. */
  public ChassisSpeeds getFieldRelativeSpeeds() {
    return ChassisSpeeds.fromRobotRelativeSpeeds(getState().Speeds, getPose().getRotation());
  }

  /**
   * Mount-corrected Pigeon yaw rate for heading damping and the precision-command stop gate.
   *
   * <p>{@code SwerveDriveState.Speeds.omegaRadiansPerSecond} is reconstructed from module states.
   * In the 2026-09-02 2 m log it integrated to {@code +8.09 deg} while the gyro-owned pose changed
   * {@code -0.67 deg}, so it is retained for drivetrain diagnosis but is not a trustworthy heading
   * rate for closed-loop damping. If the Pigeon signal reports an error, fall back to the kinematic
   * rate rather than feeding an invalid value into the controller.
   */
  public double getGyroYawRateRadiansPerSecond() {
    pigeonYawRateSignal.refresh(false);
    return pigeonYawRateSignal.getStatus().isOK()
        ? pigeonYawRateSignal.getValue().in(RadiansPerSecond)
        : getState().Speeds.omegaRadiansPerSecond;
  }

  private edu.wpi.first.math.kinematics.SwerveDriveOdometry simulatedWheels;

  /** Drive the simulated cameras from wheel motion, not their own corrections. */
  public Pose2d simulatedWheelPose() {
    var s = getStateCopy();
    if (simulatedWheels == null)
      simulatedWheels = new edu.wpi.first.math.kinematics.SwerveDriveOdometry(
          getKinematics(), s.RawHeading, s.ModulePositions, s.Pose);
    return simulatedWheels.update(s.RawHeading, s.ModulePositions);
  }

  public void resetPose(Pose2d pose) {
    simulatedWheels = null;
    super.resetPose(pose);
    // Record when the estimate was force-set so Vision can reject older, in-flight camera frames.
    lastResetTimeSeconds = Timer.getTimestamp();
  }

  /** FPGA time of the most recent pose reset (0 before any reset). */
  public double getLastResetTimeSeconds() {
    return lastResetTimeSeconds;
  }

  /**
   * Fuses a vetted vision observation into CTRE's pose estimator.
   *
   * <p>Important: validation does not happen here. The {@code Vision} subsystem owns validation,
   * covariance selection, timestamp ordering, and logging, and the {@code VisionConsumer} in
   * {@code RobotContainer} converts the timestamp to the CTRE time base before this call. This
   * separation makes it clear whether a bad pose came from camera processing policy or drivetrain
   * estimator behavior.
   */
  public void addVisionMeasurement(Pose2d pose, double timestampSeconds, Matrix<N3, N1> standardDeviations) {
    super.addVisionMeasurement(pose, timestampSeconds, standardDeviations);
  }

  public void seedFieldRelativeBlueForward() {
    setOperatorPerspectiveForward(Rotation2d.kZero);
  }

  public Command selectTranslationSysId() {
    return runOnce(() -> selectedSysIdRoutine = sysIdTranslation);
  }

  public Command selectSteerSysId() {
    return runOnce(() -> selectedSysIdRoutine = sysIdSteer);
  }

  public Command selectRotationSysId() {
    return runOnce(() -> selectedSysIdRoutine = sysIdRotation);
  }

  public Command sysIdQuasistatic(SysIdRoutine.Direction direction) {
    return selectedSysIdRoutine.quasistatic(direction);
  }

  public Command sysIdDynamic(SysIdRoutine.Direction direction) {
    return selectedSysIdRoutine.dynamic(direction);
  }

  /**
   * Runs CTRE's drivetrain simulation at 5 ms. The normal robot periodic loop is too slow for smooth
   * motor-controller simulation, so CTRE examples use a Notifier-backed update loop.
   */
  private void startSimThread() {
    lastSimTimeSeconds = Utils.getCurrentTimeSeconds();
    simNotifier = new Notifier(() -> {
      double currentTimeSeconds = Utils.getCurrentTimeSeconds();
      double dt = Math.max(0.0, Math.min(currentTimeSeconds - lastSimTimeSeconds, 0.05));
      lastSimTimeSeconds = currentTimeSeconds;
      updateSimState(dt, RobotController.getBatteryVoltage());
    });
    simNotifier.startPeriodic(0.005);
  }

  @Override
  public void periodic() {
    long periodicStart = System.nanoTime();
    /*
     * Log the fused estimator output every loop. Idea traceability: 6328 logs odometryPose and
     * estimatedPose via @AutoLogOutput. Codex's first pass logged vision *inputs* but never the fused
     * drivetrain pose, so the estimator's actual output was invisible in replay. These channels are
     * what AdvantageScope's 2D/3D Field tab and a robot model render. (Review BUG/ISSUE 4.)
     */
    var state = getState();
    long afterState = System.nanoTime();
    Command commandOwner = getCurrentCommand();
    long logStart = System.nanoTime();
    Logger.recordOutput("Drive/CommandOwner", commandOwner == null ? "None" : commandOwner.getName());
    Logger.recordOutput("Drive/PrecisionAngleHoldActive", precisionAngleHold != null);
    Logger.recordOutput("Drive/ManualDriveAllowed",
        DriverStation.isTeleopEnabled() && getDefaultCommand() != null);
    long gyroStart = System.nanoTime();
    pigeonYawRateSignal.refresh(false);
    long refreshed = System.nanoTime();
    double gyroYawRateDegreesPerSecond =
        pigeonYawRateSignal.getValue().in(DegreesPerSecond);
    boolean gyroOk = pigeonYawRateSignal.getStatus().isOK();
    double gyroHz = pigeonYawRateSignal.getAppliedUpdateFrequency();
    long afterGyro = System.nanoTime();
    double kinematicOmegaDegreesPerSecond =
        Math.toDegrees(state.Speeds.omegaRadiansPerSecond);
    long poseLogStart = System.nanoTime();
    Logger.recordOutput("Drive/Pose", state.Pose);
    Logger.recordOutput("Drive/Speeds", state.Speeds);
    Logger.recordOutput("Drive/GyroYawRateDegreesPerSecond", gyroYawRateDegreesPerSecond);
    Logger.recordOutput(
        "Drive/KinematicOmegaDegreesPerSecond", kinematicOmegaDegreesPerSecond);
    Logger.recordOutput(
        "Drive/GyroMinusKinematicOmegaDegreesPerSecond",
        gyroYawRateDegreesPerSecond - kinematicOmegaDegreesPerSecond);
    Logger.recordOutput("Drive/GyroYawRateSignalOK", gyroOk);
    Logger.recordOutput("Drive/GyroYawRateAppliedUpdateFrequencyHz", gyroHz);
    Logger.recordOutput("Drive/ModuleStates", state.ModuleStates);
    Logger.recordOutput("Drive/ModuleTargets", state.ModuleTargets);
    long poseLogEnd = System.nanoTime();
    double maximumSteeringErrorDegrees = 0.0;
    for (int i = 0; i < state.ModuleStates.length; i++) {
      double error = edu.wpi.first.math.MathUtil.angleModulus(
          state.ModuleTargets[i].angle.getRadians() - state.ModuleStates[i].angle.getRadians());
      maximumSteeringErrorDegrees = Math.max(maximumSteeringErrorDegrees, Math.abs(Math.toDegrees(error)));
    }
    long gainsLogStart = System.nanoTime();
    Logger.recordOutput("Drive/MaxAbsSteeringErrorDegrees", maximumSteeringErrorDegrees);
    Logger.recordOutput("Drive/ConfiguredDriveGains/KP", SwerveConstants.DRIVE_KP);
    Logger.recordOutput("Drive/ConfiguredDriveGains/KI", SwerveConstants.DRIVE_KI);
    Logger.recordOutput("Drive/ConfiguredDriveGains/KD", SwerveConstants.DRIVE_KD);
    Logger.recordOutput("Drive/ConfiguredDriveGains/KS", SwerveConstants.DRIVE_KS);
    Logger.recordOutput("Drive/ConfiguredDriveGains/KV", SwerveConstants.DRIVE_KV);
    Logger.recordOutput("Drive/ConfiguredDriveGains/KA", SwerveConstants.DRIVE_KA);
    Logger.recordOutput(
        "DriveToPose/Controller/ConfiguredSettleSeconds",
        AutoConstants.PRECISION_SETTLE_SECONDS);
    long gainsLogEnd = System.nanoTime();
    double moduleSpeedSum = 0.0;
    double moduleSpeedMax = 0.0;
    for (var moduleState : state.ModuleStates) {
      double speed = Math.abs(moduleState.speedMetersPerSecond);
      moduleSpeedSum += speed;
      moduleSpeedMax = Math.max(moduleSpeedMax, speed);
    }
    double moduleTargetSpeedSum = 0.0;
    double moduleTargetSpeedMax = 0.0;
    for (var moduleTarget : state.ModuleTargets) {
      double speed = Math.abs(moduleTarget.speedMetersPerSecond);
      moduleTargetSpeedSum += speed;
      moduleTargetSpeedMax = Math.max(moduleTargetSpeedMax, speed);
    }
    long speedsLogStart = System.nanoTime();
    Logger.recordOutput(
        "Drive/MeanAbsModuleSpeedMetersPerSecond",
        state.ModuleStates.length == 0 ? 0.0 : moduleSpeedSum / state.ModuleStates.length);
    Logger.recordOutput("Drive/MaxAbsModuleSpeedMetersPerSecond", moduleSpeedMax);
    Logger.recordOutput(
        "Drive/MeanAbsModuleTargetSpeedMetersPerSecond",
        state.ModuleTargets.length == 0
            ? 0.0
            : moduleTargetSpeedSum / state.ModuleTargets.length);
    Logger.recordOutput("Drive/MaxAbsModuleTargetSpeedMetersPerSecond", moduleTargetSpeedMax);
    Logger.recordOutput(
        "Drive/WheelsStopped", moduleSpeedMax <= MODULE_STOPPED_SPEED_METERS_PER_SECOND);
    long logNanos = (gyroStart - logStart) + (poseLogEnd - poseLogStart)
        + (gainsLogEnd - gainsLogStart) + (System.nanoTime() - speedsLogStart);
    Logger.recordOutput("RobotLoop/DriveGetStateMs", (afterState - periodicStart) / 1e6);
    Logger.recordOutput("RobotLoop/GyroRefreshMs", (refreshed - gyroStart) / 1e6);
    Logger.recordOutput("RobotLoop/GyroReadMs", (afterGyro - refreshed) / 1e6);
    Logger.recordOutput("RobotLoop/DriveTelemetryMs", logNanos / 1e6);
    Logger.recordOutput("RobotLoop/DrivePeriodicMs", (System.nanoTime() - periodicStart) / 1e6);
  }

  public ModuleConfig[] getModuleConfigsForDocs() {
    return new ModuleConfig[] {
        SwerveConstants.FRONT_LEFT,
        SwerveConstants.FRONT_RIGHT,
        SwerveConstants.BACK_LEFT,
        SwerveConstants.BACK_RIGHT
    };
  }
}

package frc.robot.subsystems.vision;

import static frc.robot.Constants.StaticCalibrationConstants.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.wpi.first.networktables.NetworkTable;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.networktables.PubSubOption;
import edu.wpi.first.networktables.RawSubscriber;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.Constants.SwerveConstants;
import frc.robot.Constants.VisionConstants;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.zip.GZIPOutputStream;
import org.photonvision.common.dataflow.structures.Packet;
import org.photonvision.targeting.PhotonPipelineResult;

/**
 * Disabled Test only. Separate NT subscriptions never drain a production PhotonCamera queue.
 * This class has no reference to drive, fusion, the scheduler, or motor controllers.
 */
public final class StaticCameraStation implements AutoCloseable {
  private final NetworkTableInstance nt;
  private final NetworkTable table;
  private final BiConsumer<String, String> log;
  private final String token = UUID.randomUUID().toString();
  private final ObjectMapper json = new ObjectMapper();
  private final Feed[] feeds = new Feed[LABELS.length];
  private final ObjectNode info = json.createObjectNode();
  private JsonNode capture;
  private CompletableFuture<String[]> packing;
  private double start, nextPanel;
  private long tick;
  private String previous = "", ack = "", done = "", error = "";
  private boolean clearCapture, clearSnapshot;
  private int snapshotPart;
  private String snapshotId = "";

  public StaticCameraStation(NetworkTableInstance nt, BiConsumer<String, String> log) {
    this.nt = nt;
    this.table = nt.getTable(TABLE);
    this.log = log;
    info.put("frameLength", SwerveConstants.FRAME_LENGTH_METERS);
    info.put("frameWidth", SwerveConstants.FRAME_WIDTH_METERS);
    info.put("tagSize", VisionConstants.TAG_SIZE_METERS);
    info.put("length", VisionConstants.FIELD_LENGTH_METERS);
    info.put("width", VisionConstants.FIELD_WIDTH_METERS);
    info.put("frames", FRAMES);
    info.put("partLength", PART_LENGTH);
    info.put("pitch", PITCH_DEG);
    info.set("labels", json.valueToTree(LABELS));
    info.set("yaw", json.valueToTree(YAW_DEG));
    info.set("xy", json.valueToTree(APPROX_XY_METERS));
    var tags = info.putObject("tags");
    for (var tag : VisionConstants.CUSTOM_FIELD_LAYOUT.getTags()) {
      var p = tag.pose;
      var r = p.getRotation();
      tags.putArray(Integer.toString(tag.ID)).add(p.getX()).add(p.getY()).add(p.getZ())
          .add(r.getX()).add(r.getY()).add(r.getZ());
    }
    for (int i = 0; i < feeds.length; i++) feeds[i] = new Feed(VisionConstants.CAMERAS.get(i).name());
  }

  private final class Feed {
    final String name;
    final NetworkTable source;
    final RawSubscriber raw;
    final Set<Integer> visible = new TreeSet<>();
    final Set<Long> timestamps = new HashSet<>();
    double lastSeen = Double.NEGATIVE_INFINITY;
    long previousNtTime;
    String issue = "";
    ObjectNode data;

    Feed(String name) {
      this.name = name;
      source = nt.getTable("photonvision").getSubTable(name);
      raw = source.getRawTopic("rawBytes").subscribe(
          PhotonPipelineResult.photonStruct.getTypeString(), new byte[0],
          PubSubOption.periodic(0.02), PubSubOption.sendAll(true));
      previousNtTime = raw.getLastChange();
      reset();
    }

    void reset() {
      timestamps.clear();
      data = json.createObjectNode().put("name", name);
      data.putArray("frames");
      // Discard pre-click frames. The first packet already visible cannot count as a sample.
      previousNtTime = raw.getLastChange();
    }

    double[] array(String key) {
      return source.getEntry(key).getDoubleArray(new double[0]);
    }

    void poll(double now) {
      var sample = raw.getAtomic();
      if (sample.timestamp == previousNtTime || sample.value.length == 0) return;
      previousNtTime = sample.timestamp;
      var result = PhotonPipelineResult.photonStruct.unpack(new Packet(sample.value));
      issue = "";
      lastSeen = now;
      visible.clear();
      for (var target : result.targets) visible.add(target.fiducialId);
      long time = result.metadata.captureTimestampMicros;
      if (capture == null || timestamps.size() >= FRAMES || timestamps.contains(time)) return;
      ObjectNode frame = json.createObjectNode().put("us", time)
          .put("seq", result.metadata.sequenceID).put("multi", result.multitagResult.isPresent());
      var tags = frame.putArray("tags");
      for (var target : result.targets) {
        if (!info.path("tags").has(Integer.toString(target.fiducialId))) continue;
        var t = tags.addObject().put("id", target.fiducialId)
            .put("yaw", target.getYaw()).put("pitch", target.getPitch())
            .put("ambiguity", target.getPoseAmbiguity());
        var corners = t.putArray("uv");
        for (var point : target.getDetectedCorners()) corners.add(point.x).add(point.y);
        var best = target.getBestCameraToTarget();
        if (best != null && best.getTranslation().getNorm() > 0)
          t.put("range", best.getTranslation().getNorm());
      }
      if (tags.isEmpty()) return;
      if (timestamps.isEmpty()) {
        data.set("K", json.valueToTree(array("cameraIntrinsics")));
        data.set("D", json.valueToTree(array("cameraDistortion")));
      }
      timestamps.add(time);
      data.withArray("frames").add(frame);
    }

    ObjectNode status(double now) {
      boolean live = now - lastSeen <= LIVE_SECONDS;
      var row = json.createObjectNode().put("name", name).put("live", live)
          .put("n", timestamps.size()).put("issue", issue)
          .put("intrinsics", array("cameraIntrinsics").length == 9 && array("cameraDistortion").length >= 4);
      row.set("ids", json.valueToTree(live ? visible : Set.of()));
      return row;
    }
  }

  private void request(String message, double now) throws Exception {
    if (message.isEmpty() || previous.equals(message)) return;
    previous = message;
    if (message.length() > MAX_REQUEST_LENGTH) return;
    var cmd = json.readTree(message);
    if (!token.equals(cmd.path("token").asText())) return;
    String id = UUID.fromString(cmd.path("id").asText()).toString();
    if (capture != null || packing != null) return;
    error = "";
    switch (cmd.path("op").asText()) {
      case "names" -> {
        var names = cmd.path("names");
        Set<String> unique = new HashSet<>();
        for (var n : names) {
          String s = n.asText().trim();
          if (s.isEmpty() || s.contains("/") || s.length() > MAX_NAME_LENGTH || !unique.add(s))
            throw new IllegalArgumentException("Use unique camera nicknames without slashes");
        }
        if (!names.isArray() || unique.size() != feeds.length)
          throw new IllegalArgumentException("Missing camera names");
        for (int i = 0; i < feeds.length; i++) {
          feeds[i].raw.close();
          feeds[i] = new Feed(names.get(i).asText().trim());
        }
      }
      case "capture" -> {
        for (var f : feeds) f.reset();
        capture = cmd;
        start = now;
        done = "";
      }
      case "save" -> {
        int part = cmd.path("part").asInt(-1);
        if (part == 0) {
          snapshotId = id;
          snapshotPart = 0;
        }
        if (!id.equals(snapshotId) || part != snapshotPart)
          throw new IllegalArgumentException("Restart snapshot transfer");
        log.accept(LOG + "Snapshot", message);
        clearSnapshot = true;
        ack = id + ":" + snapshotPart++;
        return;
      }
      default -> { return; }
    }
    ack = id;
  }

  private void finish() {
    var record = json.createObjectNode();
    record.set("request", capture);
    record.set("field", info);
    var cameras = record.putArray("cameras");
    for (var f : feeds) cameras.add(f.data);
    String id = capture.get("id").asText();
    capture = null;
    // Encode off the robot loop. No more writes to this capture's nodes.
    packing = CompletableFuture.supplyAsync(() -> {
      try {
        var out = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(out)) { json.writeValue(gzip, record); }
        String encoded = Base64.getEncoder().encodeToString(out.toByteArray());
        String[] parts = new String[1 + (encoded.length() + PART_LENGTH - 1) / PART_LENGTH];
        parts[0] = id;
        for (int i = 1; i < parts.length; i++)
          parts[i] = encoded.substring((i - 1) * PART_LENGTH, Math.min(i * PART_LENGTH, encoded.length()));
        return parts;
      } catch (Exception e) {
        throw new IllegalStateException("Capture encoding failed", e);
      }
    });
  }

  // LogTable retains the last value. Do not carry large camera payloads into later logs or Teleop.
  private void clearEvents() {
    if (clearCapture) log.accept(LOG + "Capture", "");
    if (clearSnapshot) log.accept(LOG + "Snapshot", "");
    clearCapture = clearSnapshot = false;
  }

  public void update(String logError, boolean logBusy) {
    clearEvents();
    double now = Timer.getFPGATimestamp();
    try {
      request(table.getEntry("Request").getString(""), now);
      for (var f : feeds) {
        try { f.poll(now); }
        catch (RuntimeException e) { f.issue = "Unreadable PhotonVision frame"; }
      }
      if (capture != null && (now - start >= CAPTURE_SECONDS
          || Arrays.stream(feeds).allMatch(f -> f.timestamps.size() == FRAMES))) finish();
      if (packing != null && packing.isDone()) {
        var ready = packing;
        packing = null;
        String[] parts = ready.join();
        log.accept(LOG + "Capture", String.join(":", parts));
        clearCapture = true;
        table.getEntry("Capture").setStringArray(parts);
        done = parts[0];
      }
    } catch (Exception ex) {
      error = String.valueOf(ex.getMessage());
    }
    if (now < nextPanel) return;
    nextPanel = now + PANEL_SECONDS;
    var panel = json.createObjectNode().put("token", token).put("tick", ++tick)
        .put("ack", ack).put("done", done).put("error", error).put("logError", logError)
        .put("logBusy", logBusy).put("busy", capture != null || packing != null);
    panel.set("field", info);
    var rows = panel.putArray("cameras");
    for (var f : feeds) rows.add(f.status(now));
    table.getEntry("Panel").setString(panel.toString());
  }

  @Override public void close() {
    for (var f : feeds) f.raw.close();
    clearEvents();
    table.getEntry("Panel").setString("");
    table.getEntry("Capture").setStringArray(new String[0]);
  }
}

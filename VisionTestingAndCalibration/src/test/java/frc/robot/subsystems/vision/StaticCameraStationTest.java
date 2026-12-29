package frc.robot.subsystems.vision;

import static frc.robot.Constants.StaticCalibrationConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.wpi.first.math.geometry.Transform3d;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.networktables.RawPublisher;
import frc.robot.Constants.VisionConstants;
import java.io.ByteArrayInputStream;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.Test;
import org.photonvision.common.dataflow.structures.Packet;
import org.photonvision.targeting.*;

class StaticCameraStationTest {
  private static byte[] frame(int n, int count) {
    var targets = new ArrayList<PhotonTrackedTarget>();
    int[] ids = {17,18,19,20,21,24,25,26,27,28,29,30,31,32,99};
    var pts = List.of(new TargetCorner(1, 2), new TargetCorner(3, 2),
        new TargetCorner(3, 0), new TargetCorner(1, 0));
    for (int j = 0; j < count; j++)
      targets.add(new PhotonTrackedTarget(0, 1, 2, 0, ids[j], -1, 0, new Transform3d(),
          new Transform3d(), .1, pts, pts));
    var result = new PhotonPipelineResult(n, n * 20000L, n * 20000L + 5, 0, targets);
    Packet packet = new Packet(16384);
    PhotonPipelineResult.photonStruct.pack(packet, result);
    return packet.getWrittenDataCopy();
  }

  @Test void allSurveyedTagsAndDistinctPostClickFramesOnly() throws Exception {
    var mapper = new ObjectMapper();
    var logs = new HashMap<String, String>();
    try (var nt = NetworkTableInstance.create(); var station = new StaticCameraStation(nt, logs::put)) {
      var input = nt.getTable(TABLE);
      var publishers = new ArrayList<RawPublisher>();
      for (var cam : VisionConstants.CAMERAS) {
        var table = nt.getTable("photonvision").getSubTable(cam.name());
        publishers.add(table.getRawTopic("rawBytes").publish(PhotonPipelineResult.photonStruct.getTypeString()));
        table.getEntry("cameraIntrinsics").setDoubleArray(new double[]{500,0,320,0,500,240,0,0,1});
        table.getEntry("cameraDistortion").setDoubleArray(new double[8]);
      }
      station.update("", false);
      var token = mapper.readTree(input.getEntry("Panel").getString("")).get("token").asText();
      var id = UUID.randomUUID().toString();
      var cmd = mapper.createObjectNode().put("token",token).put("id",id).put("op","capture")
          .put("x", 1.234).put("y", 3.21).put("corner","RR").put("heading",90);
      publishers.get(0).set(frame(1,1));
      input.getEntry("Request").setString(cmd.toString());
      station.update("", false);
      int[] counts = {1,3,15,0};
      for(int t = 2; t <= FRAMES + 1; t++) {
        for(int i=0; i<counts.length; i++) publishers.get(i).set(frame(t, counts[i]));
        station.update("", false);
        publishers.get(0).set(frame(t, 1));
        station.update("", false);
      }
      for(int i=0;i<500 && !logs.containsKey(LOG+"Capture");i++){
        Thread.sleep(10);
        station.update("", false);
      }
      String[] parts = input.getEntry("Capture").getStringArray(new String[0]);
      assertEquals(String.join(":", parts), logs.get(LOG+"Capture"));
      assertEquals(id, parts[0]);
      var record = mapper.readTree(new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder()
          .decode(String.join("", Arrays.copyOfRange(parts,1,parts.length))))));
      assertEquals(1.234, record.at("/request/x").asDouble());
      for(int i=0;i<4;i++){
        var cam = record.get("cameras").get(i);
        var frames = cam.get("frames");
        assertEquals(i==3?0:FRAMES, frames.size(), cam.get("name").asText());
        if(i!=3){
          assertEquals(9,cam.get("K").size());
          assertEquals(40000,frames.get(0).get("us").asLong());
          assertEquals(Math.min(14,counts[i]),frames.get(0).get("tags").size());
          assertEquals(8,frames.get(0).at("/tags/0/uv").size());
        }
      }
      cmd.put("op","save").put("part",0).put("total",1).put("chunk","demo");
      input.getEntry("Request").setString(cmd.toString());
      station.update("",false);
      assertEquals(cmd.toString(), logs.get(LOG+"Snapshot"));
      publishers.forEach(RawPublisher::close);
    }
  }
}

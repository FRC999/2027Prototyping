package team999.dashboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.wpi.first.smartdashboard.gui.StaticWidget;
import edu.wpi.first.smartdashboard.properties.Property;
import edu.wpi.first.smartdashboard.robot.Robot;
import edu.wpi.first.wpilibj.tables.IRemote;
import edu.wpi.first.wpilibj.tables.ITable;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.zip.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** SmartDashboard extension and offline viewer. All disk and solver operations are laptop-only. */
public final class StaticCameraWidget extends StaticWidget {
  public static final String NAME = "Team 999 Static Camera Calibration";
  private static final Color NAVY = new Color(0x142e45), TEAL = new Color(0x006954);
  private static final Path HOME = Path.of(System.getenv("LOCALAPPDATA"), "Team999", "CameraCalibration");
  private static final Path SESSIONS = HOME.resolve("sessions");
  private static final ObjectMapper JSON = new ObjectMapper();
  private final javax.swing.Timer timer = new javax.swing.Timer(100, e -> poll());
  private final JTabbedPane tabs = new JTabbedPane();
  private final JLabel status = new JLabel("Enter the laser corner in meters."), center = new JLabel();
  private final JLabel sessionLabel = new JLabel(), logStatus = new JLabel();
  private final JTextField x = new JTextField(9), y = new JTextField(9);
  private final JTextField[] names = fields(4), heights = fields(4), sigmas = fields(4), noise = fields(3);
  private final String[] labels = {"Rear left", "Rear right", "Left rail", "Right rail"};
  private final String[] noiseKeys = {"cornerMm","headingDeg","tagMm"};
  private final ButtonGroup corner = new ButtonGroup(), heading = new ButtonGroup();
  private final JTextArea feeds = area(), results = area(), history = area();
  private final JComboBox<String> selected = new JComboBox<>(labels);
  private final JButton capture = button("Capture position", this::capturePosition);
  private final JButton undo = button("Undo last", () -> toggleCapture(-1));
  private final JButton solve = button("Calculate poses", this::calculate);
  private final JButton save = button("Save calibration to log", this::snapshot);
  private final JButton apply = button("Apply setup", this::applySetup);
  private final JButton open = button("Open session or WPILOG…", this::openSession);
  private final JButton fresh = button("New session", this::newSession);
  private final JButton exclude = button("Exclude / restore #", this::toggleSelected);
  private final JTextField number = new JTextField(4);
  private final JCheckBox holdout = new JCheckBox("Validation only");
  private ITable table;
  private boolean offline, working, synced;
  private ObjectNode doc = blank();
  private JsonNode panel;
  private String token = "", last = "", waiting = "", nameRequest = "", upload = "";
  private int part, size, total;
  private String packed;
  private long lastChange, sent;
  private static String uuid() { return UUID.randomUUID().toString(); }

  private static ObjectNode blank() {
    var out = JSON.createObjectNode().put("schema",1).put("session",uuid());
    out.putArray("captures");
    out.putArray("excluded");
    return out;
  }

  private static JTextField[] fields(int n) {
    var a = new JTextField[n];
    Arrays.setAll(a, i -> new JTextField(9));
    return a;
  }

  private static JTextArea area() {
    var a = new JTextArea();
    a.setEditable(false);
    a.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
    a.setForeground(NAVY);
    a.setMargin(new Insets(8, 8, 8, 8));
    return a;
  }

  private JButton button(String label, Runnable action) {
    JButton b = new JButton(label);
    b.addActionListener(e -> {
      try { action.run(); }
      catch (Exception ex) { message(ex.getMessage()); }
      controls();
    });
    return b;
  }

  private static JPanel row(Object... children) {
    JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
    for (Object o : children) p.add(o instanceof Component c ? c : new JLabel(o.toString()));
    return p;
  }

  private static JPanel page(Component top, Component main, Component bottom) {
    var p = new JPanel(new BorderLayout(4, 5));
    p.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
    p.add(top, BorderLayout.NORTH);
    p.add(main, BorderLayout.CENTER);
    p.add(bottom, BorderLayout.SOUTH);
    return p;
  }

  private JPanel radios(String title, ButtonGroup group, String[] values, String[] titles) {
    var p = new JPanel(new GridLayout(2, 2));
    p.setBorder(BorderFactory.createTitledBorder(title));
    for (int i=0; i<values.length; i++) {
      var b = new JRadioButton(titles[i], i==0);
      b.setActionCommand(values[i]);
      b.addActionListener(e -> displayCenter());
      group.add(b);
      p.add(b);
    }
    return p;
  }

  @Override public void init() {
    if (!offline) table = Robot.getTable("Team999/StaticCamera");
    setVisible(offline);
    setOpaque(true);
    setLayout(new BorderLayout());
    setPreferredSize(new Dimension(944, 515));
    var title = new JLabel("  Static camera calibration     /     TEAM 999     /     "
        + (offline ? "OFFLINE" : "DISABLED TEST"));
    title.setOpaque(true);
    title.setBackground(NAVY);
    title.setForeground(Color.WHITE);
    title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
    title.setPreferredSize(new Dimension(500, 37));
    add(title, BorderLayout.NORTH);
    var pose = new JPanel(new GridLayout(1,3,6,0));
    pose.add(radios(" Bare frame corner ", corner, new String[]{"FL","FR","RL","RR"},
        new String[]{"Front left","Front right","Rear left","Rear right"}));
    pose.add(radios(" Robot heading ", heading, new String[]{"0","90","-90","180"},
        new String[]{"0° (+X)","+90° (+Y)","−90° (−Y)","180° (−X)"}));
    var coords = new JPanel(new GridLayout(2,1));
    coords.setBorder(BorderFactory.createTitledBorder(" Corner on field · meters "));
    coords.add(row("X (m)", x));
    coords.add(row("Y (m)", y));
    pose.add(coords);
    var listener = new DocumentListener() {
      public void changedUpdate(DocumentEvent e) { displayCenter(); }
      public void insertUpdate(DocumentEvent e) { displayCenter(); }
      public void removeUpdate(DocumentEvent e) { displayCenter(); }
    };
    x.getDocument().addDocumentListener(listener);
    y.getDocument().addDocumentListener(listener);
    center.setForeground(TEAL);
    var top = new JPanel(new BorderLayout());
    top.add(pose, BorderLayout.CENTER);
    top.add(row(center), BorderLayout.SOUTH);
    capture.setBackground(TEAL);
    capture.setForeground(Color.WHITE);
    tabs.addTab("Capture",page(top,new JScrollPane(feeds),row(capture,undo,holdout)));
    var grid = new JPanel(new GridLayout(labels.length+1,4,8,6));
    for (String t : new String[]{"Slot","PhotonVision name","Lens height (mm)","Height 1σ (mm)"})
      grid.add(new JLabel(t));
    for (int i=0;i<labels.length;i++) {
      grid.add(new JLabel(labels[i]));
      grid.add(names[i]); grid.add(heights[i]); grid.add(sigmas[i]);
    }
    tabs.addTab("Camera setup",page(row("Optional physical measurements · leave unknown values blank"),
        grid,row("Other 1σ estimates", "Corner (mm)",noise[0],"Yaw (°)",noise[1],"Tag (mm)",noise[2],apply)));
    selected.addActionListener(e -> showResults());
    tabs.addTab("Results",page(row("Camera",selected," · XYZ in mm · angles in degrees"),
        new JScrollPane(results),row("Free fit is independent of measured height. Select text to copy.")));
    tabs.addTab("Session log",page(row(sessionLabel,open,fresh),new JScrollPane(history),
        row(number,exclude,"     ",logStatus)));
    add(tabs,BorderLayout.CENTER);
    var bottom = new JPanel(new BorderLayout());
    status.setForeground(TEAL);
    bottom.add(status, BorderLayout.CENTER);
    bottom.add(row(solve,save), BorderLayout.EAST);
    bottom.setBorder(BorderFactory.createEmptyBorder(3,10,3,3));
    add(bottom,BorderLayout.SOUTH);
    try {
      Files.createDirectories(SESSIONS);
      Path active = HOME.resolve("active.txt");
      if (Files.exists(active)) {
        Path file=SESSIONS.resolve(UUID.fromString(Files.readString(active).trim())+".json");
        if (Files.exists(file)) load((ObjectNode)JSON.readTree(file.toFile()));
      }
    } catch (Exception e) { message("Open session manually. "+e.getMessage()); }
    if (offline) tabs.setSelectedIndex(3);
    displayCenter();
    refresh();
    controls();
  }

  @Override public void propertyChanged(Property property) {}
  @Override public void addNotify() { super.addNotify(); if(!offline) timer.start(); }
  @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

  private void message(String s) {
    status.setText(" "+s);
    status.setToolTipText(s);
  }

  private static double value(JTextField field) {
    double v = Double.parseDouble(field.getText().trim());
    if (!Double.isFinite(v)) throw new IllegalArgumentException("Use a finite number");
    return v;
  }

  private static void optional(ArrayNode row, JTextField field) {
    if (field.getText().isBlank()) row.addNull();
    else {
      double v = value(field);
      if (v <= 0) throw new IllegalArgumentException("Height and its uncertainty must be positive");
      row.add(v);
    }
  }

  private void setup() {
    var h=JSON.createArrayNode();
    var n=JSON.createArrayNode();
    var errors=JSON.createObjectNode();
    Set<String> unique=new HashSet<>();
    for(int i=0;i<labels.length;i++){
      String name=names[i].getText().trim();
      if(name.isBlank() || name.contains("/") || !unique.add(name))
        throw new IllegalArgumentException("Enter four distinct camera names");
      n.add(name);
      var pair=h.addArray();
      optional(pair,heights[i]);
      optional(pair,sigmas[i]);
    }
    for (int i=0;i<noise.length;i++) if(!noise[i].getText().isBlank()){
      double v=value(noise[i]);
      if(v<0) throw new IllegalArgumentException("Uncertainty cannot be negative");
      errors.put(noiseKeys[i],v);
    }
    if(!h.equals(doc.path("heights")) || !errors.equals(doc.path("noise")) || !n.equals(doc.path("names")))
      doc.remove("results");
    doc.set("heights",h);
    doc.set("noise",errors);
    doc.set("names",n);
  }

  private void applySetup() {
    setup();
    persist();
    if(!offline) syncNames();
    refresh();
    message("Setup stored on this laptop.");
  }

  private void syncNames() {
    if(panel==null || !doc.has("names")) return;
    synced=true;
    for (int i=0;i<names.length;i++)
      synced &= doc.get("names").get(i).asText().equals(panel.path("cameras").path(i).path("name").asText());
    if(!synced){
      var cmd=command("names");
      cmd.set("names",doc.get("names"));
      nameRequest=cmd.get("id").asText();
      send(cmd);
    }
  }

  private static double[] robotCenter(JsonNode req, JsonNode field) {
    String key=req.get("corner").asText();
    double dx=field.get("frameLength").asDouble()*(key.charAt(0)=='F'?.5:-.5);
    double dy=field.get("frameWidth").asDouble()*(key.charAt(1)=='L'?.5:-.5);
    double a=Math.toRadians(req.get("heading").asDouble());
    return new double[]{req.get("x").asDouble()-dx*Math.cos(a)+dy*Math.sin(a),
        req.get("y").asDouble()-dx*Math.sin(a)-dy*Math.cos(a)};
  }

  private ObjectNode pose() {
    return JSON.createObjectNode().put("x",value(x)).put("y",value(y))
        .put("corner",corner.getSelection().getActionCommand())
        .put("heading",Integer.parseInt(heading.getSelection().getActionCommand()));
  }

  private void displayCenter(){
    try{
      var request=pose();
      double[] xy=robotCenter(request,panel.path("field"));
      center.setText(fmt("Robot center     X %.5f m     Y %.5f m     Heading %d°",
          xy[0],xy[1],request.get("heading").asInt()));
    } catch(Exception e) {center.setText("Enter X and Y in meters.");}
  }

  private static String fmt(String format,Object... args){ return String.format(Locale.ROOT,format,args); }

  private ObjectNode command(String op) {
    return JSON.createObjectNode().put("op",op).put("token",token).put("id",uuid());
  }

  private void send(ObjectNode cmd){
    if(!table.putString("Request",cmd.toString())) throw new IllegalStateException("Request rejected");
    sent=System.nanoTime();
  }

  private void capturePosition(){
    var cmd=command("capture");
    cmd.setAll(pose());
    setup();
    for(int i=0;i<names.length;i++)
      if(!names[i].getText().trim().equals(panel.path("cameras").path(i).path("name").asText()))
        throw new IllegalArgumentException("Apply camera names first.");
    cmd.put("session",doc.get("session").asText()).put("validation",holdout.isSelected());
    for(String key:List.of("heights","noise","names")) cmd.set(key,doc.get(key));
    send(cmd);
    waiting=cmd.get("id").asText();
    message("Capturing surveyed tags…");
  }

  private void controls(){
    boolean idle=!working && waiting.isEmpty() && upload.isEmpty() && nameRequest.isEmpty();
    boolean live=idle && !offline && !token.isEmpty() && !panel.path("busy").asBoolean();
    capture.setEnabled(live && synced);
    save.setEnabled(live && !captures().isEmpty() && !panel.path("logBusy").asBoolean());
    undo.setEnabled(idle && !captures().isEmpty());
    solve.setEnabled(idle && !captures().isEmpty());
    open.setEnabled(idle); fresh.setEnabled(idle); exclude.setEnabled(idle);
    apply.setEnabled(idle);
  }

  private void disconnected(){
    if(!token.isEmpty()) {
      if(!waiting.isEmpty() || !upload.isEmpty()) message("Interrupted. Check WPILOG before retrying.");
      token=upload=waiting=nameRequest="";
      packed=null;
      synced=false;
    }
    setVisible(false);
    controls();
  }

  private void poll(){
    try{
      String raw=table.getString("Panel","");
      long now=System.nanoTime();
      if(raw.isBlank() || !((IRemote)table).isConnected()){ last=""; disconnected(); return; }
      if(raw.equals(last)){
        if(now-lastChange>1200000000L) disconnected();
        return;
      }
      boolean first=last.isEmpty();
      last=raw;
      lastChange=now;
      if(first)return;
      panel=JSON.readTree(raw);
      String current=panel.get("token").asText();
      if(!current.equals(token)){
        disconnected();
        token=current;
        if(!doc.has("names")) {
          for(int i=0;i<names.length;i++)
            names[i].setText(panel.path("cameras").path(i).path("name").asText());
          synced=true;
        } else syncNames();
        displayCenter();
      }
      setVisible(true);
      String ack=panel.path("ack").asText();
      String error=panel.path("error").asText();
      logStatus.setText(panel.path("logBusy").asBoolean() ? "Log rotating" : panel.path("logError").asText());
      if(!error.isEmpty() || (now-sent>15000000000L && (!waiting.isEmpty()||!upload.isEmpty()||!nameRequest.isEmpty()))){
        message(error.isEmpty()?"Transfer timed out. Check session log.":error);
        waiting=upload=nameRequest="";
        packed=null;
      }
      if(!nameRequest.isEmpty() && ack.equals(nameRequest)){
        nameRequest="";
        synced=true;
      }
      if(!waiting.isEmpty() && waiting.equals(panel.path("done").asText())){
        String[] parts=table.getStringArray("Capture",new String[0]);
        if(parts.length>1 && parts[0].equals(waiting)){
          waiting="";
          String encoded=String.join("",Arrays.copyOfRange(parts,1,parts.length));
          try(var zip=new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)))){
            var cap=JSON.readTree(zip);
            captures().add(cap);
            doc.remove("results");
            persist();
            refresh();
            message("Position recorded. See Session log for details.");
          }
        }
      }
      if(!upload.isEmpty() && ack.equals(upload+":"+part)){
        if(++part==total){
          upload="";packed=null;
          if (!panel.path("logError").asText("").isEmpty() || panel.path("logBusy").asBoolean())
            message("Log writer reports a problem. Check Session log and save again.");
          else message(doc.has("results") ? "Robot acknowledged inputs and fits. Close log to download."
              : "Robot acknowledged inputs only. Calculate poses to save fits.");
        } else sendPart();
      }
      liveRows();
      controls();
    } catch(Exception ex){ message("Calibration error. "+ex.getMessage());controls(); }
  }
  private ArrayNode captures(){ return doc.withArray("captures"); }

  private boolean excluded(JsonNode c){
    for(var id:doc.withArray("excluded")) if(id.equals(c.at("/request/id"))) return true;
    return false;
  }

  private final int[] counts = new int[4];
  private final String[] coverage = new String[4];

  private void refresh(){
    sessionLabel.setText("Session "+doc.get("session").asText().substring(0,8)+"    "+captures().size()+" records");
    StringBuilder lines=new StringBuilder("  #   Corner X (m)    Y (m)    Yaw   Use       Frames and tag IDs per camera\n");
    int index=0;
    for(var cap:captures()){
      var r=cap.path("request");
      String use=excluded(cap)?"Excluded":r.path("validation").asBoolean()?"Validate":"Fit";
      lines.append(fmt("%3d   %2s  %9.5f %9.5f %4d°   %-9s", ++index,r.path("corner").asText(),
          r.path("x").asDouble(),r.path("y").asDouble(),r.path("heading").asInt(),use));
      for(var cam:cap.path("cameras")){
        var ids=new TreeSet<Integer>();
        for(var f:cam.path("frames")) for(var t:f.path("tags")) ids.add(t.get("id").asInt());
        lines.append("  ").append(cam.path("frames").size()).append("×").append(ids);
      }
      lines.append("\n");
    }
    history.setText(lines.toString());
    history.setCaretPosition(history.getDocument().getLength());
    for(int i=0;i<counts.length;i++){
      Set<String> positions=new HashSet<>();
      Set<Integer> ids=new HashSet<>();
      for(var cap:captures()){
        if(excluded(cap) || cap.at("/request/validation").asBoolean()) continue;
        var camera=cap.path("cameras").path(i);
        if(camera.path("frames").isEmpty()) continue;
        var req=cap.get("request");
        var xy=robotCenter(req,cap.get("field"));
        positions.add(fmt("%.6f,%.6f,%d",xy[0],xy[1],req.get("heading").asInt()));
        for(var f:camera.get("frames")) for(var t:f.get("tags")) ids.add(t.get("id").asInt());
      }
      counts[i]=positions.size();
      coverage[i]=ids.isEmpty()?"No observations":ids.size()+" tags · "+(ids.contains(21)||ids.contains(24)?"high pair seen":"try higher tags");
    }
    showResults();
  }

  private void liveRows(){
    var line=new StringBuilder("CAMERA        LIVE    TAG IDs                       FRAMES   POSITIONS   COVERAGE\n\n");
    for(int i=0;i<labels.length;i++){
      var row=panel.path("cameras").path(i);
      String issue=row.path("issue").asText();
      if(issue.isBlank()) issue=(!row.path("intrinsics").asBoolean() && row.path("live").asBoolean())
          ?"Check intrinsics":coverage[i];
      line.append(fmt("%-13s %-7s %-28s %2d/%-3d   %5d      %s\n\n",labels[i],
          row.path("live").asBoolean()?"Yes":"No",row.path("ids").toString(),
          row.path("n").asInt(),panel.at("/field/frames").asInt(),counts[i],issue));
    }
    if(!feeds.getText().equals(line.toString())) feeds.setText(line.toString());
  }

  private void toggleSelected(){
    int position=Integer.parseInt(number.getText().trim());
    if(position<1)throw new IllegalArgumentException("Choose a positive record number.");
    toggleCapture(position-1);
  }

  private void toggleCapture(int idx) {
    if(idx==-1){
      idx=captures().size()-1;
      while(idx>=0 && excluded(captures().get(idx)))idx--;
    }
    if(idx<0 || idx>=captures().size())throw new IllegalArgumentException("Choose a record number.");
    var ids=doc.withArray("excluded");
    var id=captures().get(idx).at("/request/id");
    int i=0;
    while(i<ids.size() && !ids.get(i).equals(id))i++;
    if(i<ids.size())ids.remove(i);else ids.add(id);
    doc.remove("results");
    persist();refresh();
    message("Record #"+(idx+1)+" updated. Original frames retained.");
  }

  private String cell(JsonNode array,int i) {
    return array.path(i).isNumber()?fmt("%.4f",array.path(i).asDouble()):"—";
  }

  private void showResults(){
    int idx=selected.getSelectedIndex();
    JsonNode r=doc.path("results").path("cameras").path(idx);
    if(!r.has("free")){
      results.setText(r.path("error").asText("Calculate poses to view results."));
      return;
    }
    var out=new StringBuilder("              Free      Bearings     Height fit       Free fit 95% interval\n");
    String[] keys={"X","Y","Z","Roll","Pitch","Yaw"};
    for(int i=0;i<keys.length;i++)
      out.append(fmt("%-7s %11s  %11s   %11s       %11s … %11s\n",keys[i],cell(r.path("free"),i),
          cell(r.path("bearing"),i),cell(r.path("assisted"),i),
          cell(r.path("interval95").path(0),i),cell(r.path("interval95").path(1),i)));
    if(r.has("heightDifferenceMm"))
      out.append(fmt("\nFree Z minus measured height   %+.2f mm\n",r.get("heightDifferenceMm").asDouble()));
    if(!r.has("interval95"))out.append("Intervals unavailable. Vary position, distance and elevation.\n");
    if(r.has("warning"))out.append(r.get("warning").asText()).append("\n");
    for(var issue:r.path("issues"))out.append(issue.asText()).append("\n");
    out.append(fmt("Median within-capture scatter %.3f px%n",r.path("medianScatterPx").asDouble()));
    out.append("Positions ").append(r.path("positions")).append("   Tags ").append(r.path("ids")).append("\n");
    for(String key:List.of("validation","heldOut")){
      List<Double> errors=new ArrayList<>();
      for(var row:r.path(key)) errors.add(row.path("xyErrorMm").asDouble());
      if(errors.isEmpty())continue;
      Collections.sort(errors);
      int n=errors.size();
      out.append(fmt("%s XY error (known yaw)   median %.1f mm    worst %.1f mm   n=%d\n",
          key.equals("heldOut")?"Independent":"Leave-one-out",
          (errors.get(n/2)+errors.get((n-1)/2))/2,errors.get(n-1),n));
    }
    for(String key:List.of("free","assisted")){
      var v=r.path(key);
      if(!v.isArray())continue;
      out.append(fmt("\n%s   measuredCamera(%s, %.6f, %.6f, %.6f, %.4f, %.4f, %.4f)\n",
          key,r.get("name"),v.get(0).asDouble()/1000,v.get(1).asDouble()/1000,v.get(2).asDouble()/1000,
          v.get(3).asDouble(),v.get(4).asDouble(),v.get(5).asDouble()));
    }
    out.append("\nOmitted tags      XY shift      Yaw shift\n");
    for(var o:r.path("omissions")){
      var d=o.get("change");
      out.append(fmt("%-16s %7.2f mm    %+8.3f°\n",o.get("ids"),Math.hypot(d.get(0).asDouble(),
          d.get(1).asDouble()),d.get(5).asDouble()));
    }
    out.append("\nTag   Geometric (m)   PhotonVision (m)   Difference (mm)\n");
    for(var check:r.path("rangeChecks")){
      double a=check.get("geometricM").asDouble(),b=check.get("reportedM").asDouble();
      out.append(fmt("%3d      %8.4f          %8.4f          %+8.2f\n",check.get("tag").asInt(),a,b,1000*(b-a)));
    }
    results.setText(out.toString());
    results.setCaretPosition(0);
  }

  private Path file(){ return SESSIONS.resolve(UUID.fromString(doc.get("session").asText())+".json"); }

  private void persist(){
    try{
      var tmp=Files.createTempFile(SESSIONS,"session-",".tmp");
      JSON.writeValue(tmp.toFile(),doc);
      Files.move(tmp,file(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
      Files.writeString(HOME.resolve("active.txt"),doc.get("session").asText());
    }catch(IOException ex){throw new UncheckedIOException(ex);}
  }

  private void load(ObjectNode incoming) {
    UUID.fromString(incoming.path("session").asText());
    if(incoming.path("schema").asInt()!=1 || !incoming.path("captures").isArray())
      throw new IllegalArgumentException("Unsupported session format");
    doc=incoming;
    for(int i=0;i<labels.length;i++){
      names[i].setText(doc.path("names").path(i).asText(
          doc.at("/captures/0/cameras/"+i+"/name").asText("camera-"+i)));
      heights[i].setText(doc.path("heights").path(i).path(0).asText(""));
      sigmas[i].setText(doc.path("heights").path(i).path(1).asText(""));
    }
    for(int i=0;i<noise.length;i++) noise[i].setText(doc.path("noise").path(noiseKeys[i]).asText(""));
    refresh();
  }

  private void newSession(){
    var old=doc;
    doc=blank();
    for(String key:List.of("heights","names","noise"))if(old.has(key))doc.set(key,old.get(key));
    persist();refresh();
    message("New session. Previous session is still on disk.");
  }

  private <T> void worker(Callable<T> task, Consumer<T> onSuccess){
    working=true;
    controls();
    new SwingWorker<T,Void>(){
      @Override protected T doInBackground() throws Exception { return task.call(); }
      @Override protected void done(){
        working=false;
        try{onSuccess.accept(get());}
        catch(Exception e){message(String.valueOf(e.getCause()==null?e:e.getCause()));}
        controls();
      }
    }.execute();
  }

  private static ObjectNode runPython(Path source,boolean extract) throws Exception {
    var output=Files.createTempFile(HOME,"analysis-",".json");
    var args=new ArrayList<>(List.of(HOME.resolve("venv/Scripts/python.exe").toString(),"-B",
        HOME.resolve("solve.py").toString(),source.toString(),output.toString()));
    if(extract)args.add("--extract");
    try{
      var process=new ProcessBuilder(args).redirectErrorStream(true).start();
      String log=new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
      int code=process.waitFor();
      Files.writeString(HOME.resolve("solver.log"),log);
      if(code!=0)throw new IOException("See solver.log · "+log.strip().lines().reduce((a,b)->b).orElse("Error"));
      return (ObjectNode)JSON.readTree(output.toFile());
    }finally{ Files.deleteIfExists(output); }
  }

  private void openSession(){
    var dialog=new JFileChooser(SESSIONS.toFile());
    if(dialog.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
    Path path=dialog.getSelectedFile().toPath();
    worker(()->path.toString().toLowerCase(Locale.ROOT).endsWith(".wpilog")
        ?runPython(path,true):(ObjectNode)JSON.readTree(path.toFile()),incoming->{
      // Open a working copy so an older snapshot can never overwrite newer local observations.
      incoming.put("session",uuid());
      load(incoming);
      if(!offline)syncNames();
      persist();
      message("Opened working copy. Original preserved.");
    });
  }

  private void calculate(){
    setup();persist();
    Path source=file();
    message("Solving on laptop…");
    worker(()->runPython(source,false),solution->{
      doc.set("results",solution.get("results"));
      persist();refresh();tabs.setSelectedIndex(2);
      message("Completed. Results saved locally.");
    });
  }

  private void snapshot(){
    setup();persist();
    if(!panel.path("logError").asText("").isEmpty()) message("Check log status before closing the log.");
    String sourceToken=token;
    var copy=doc.deepCopy();
    worker(()->{
      var out=new ByteArrayOutputStream();
      try(var zip=new GZIPOutputStream(out)){JSON.writeValue(zip,copy);}
      return Base64.getEncoder().encodeToString(out.toByteArray());
    },encoded->{
      if(!sourceToken.equals(token)){message("Mode changed. Save again.");return;}
      packed=encoded;
      size=panel.at("/field/partLength").asInt();
      total=(packed.length()+size-1)/size;
      part=0;
      upload=uuid();
      sendPart();
    });
  }

  private void sendPart(){
    var packet=command("save").put("id",upload).put("part",part).put("total",total)
        .put("chunk",packed.substring(part*size,Math.min((part+1)*size,packed.length())));
    send(packet);
    message("Sending snapshot to robot · "+(part+1)+" / "+total);
  }

  public static void main(String[] args){
    SwingUtilities.invokeLater(()->{
      var w=new StaticCameraWidget();
      w.offline=true;
      w.init();
      JFrame frame=new JFrame(NAME);
      frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
      frame.add(w);
      frame.pack();
      frame.setVisible(true);
    });
  }
}

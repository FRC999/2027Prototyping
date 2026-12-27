package team999.dashboard;

import edu.wpi.first.smartdashboard.gui.StaticWidget;
import edu.wpi.first.smartdashboard.properties.Property;
import edu.wpi.first.smartdashboard.robot.Robot;
import edu.wpi.first.wpilibj.tables.IRemote;
import edu.wpi.first.wpilibj.tables.ITable;
import java.awt.*;
import java.util.Locale;
import javax.swing.*;

/** Teleop-only SmartDashboard panel. It sends one atomic request per click. */
public final class TeleopGoalWidget extends StaticWidget {
  public static final String NAME = "Team 999 Teleop Move";
  private static final Color NAVY = new Color(0x142e45);
  private static final Color TEAL = new Color(0x006954);
  private static final Color RED = new Color(0xa12f28);
  private final JTextField x = new JTextField(7), y = new JTextField(7), yaw = new JTextField(6);
  private final JSpinner speed = new JSpinner(new SpinnerNumberModel(0, 0, 100, 1));
  private final JButton move = new JButton("Move to position");
  private final JButton cancel = new JButton("Stop");
  private final JLabel current = new JLabel(), limit = new JLabel(), status = new JLabel();
  private final JLabel target = new JLabel(), error = new JLabel();
  private final Timer timer = new Timer(100, e -> refresh());
  private ITable table;
  private String ticket = "", last = "", pending = "";
  private long lastUpdate;
  private double reference, rotationReference;
  private boolean initialized;

  @Override public void init() {
    table = Robot.getTable("Team999/TeleopGoal");
    setVisible(false);
    setLayout(new GridLayout(0, 1, 0, 4));
    setBackground(new Color(0xf1f5f8));
    setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
    JLabel title = new JLabel("  TEAM 999    /    TELEOP MOVE");
    title.setOpaque(true);
    title.setBackground(NAVY);
    title.setForeground(Color.WHITE);
    title.setFont(title.getFont().deriveFont(Font.BOLD, 17f));
    add(title);
    add(current);
    JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
    fields.setOpaque(false);
    speed.setPreferredSize(new Dimension(75, 27));
    for (var field : new JComponent[]{x, y, yaw}) {
      field.setPreferredSize(new Dimension(field.getPreferredSize().width, 27));
    }
    fields.add(new JLabel("X (m)")); fields.add(x);
    fields.add(new JLabel("Y (m)")); fields.add(y);
    fields.add(new JLabel("Yaw (°)")); fields.add(yaw);
    fields.add(new JLabel("Speed (%)")); fields.add(speed);
    add(fields);
    add(limit);
    add(target);
    add(error);
    JPanel buttons = new JPanel(new GridLayout(1, 2, 12, 0));
    move.setForeground(TEAL);
    cancel.setForeground(RED);
    buttons.add(move);
    buttons.add(cancel);
    add(buttons);
    add(status);
    move.addActionListener(e -> startMove());
    cancel.addActionListener(e -> send("cancel"));
    speed.addChangeListener(e -> showLimit());
    setPreferredSize(new Dimension(595, 294));
  }

  private void showLimit() {
    double fraction = (int) speed.getValue() / 100.0;
    limit.setText(String.format(Locale.ROOT, "  Limits    %.3f m/s    ·    %.1f°/s    ·    0%% holds position",
        reference * fraction, rotationReference * fraction));
  }

  private void startMove() {
    try {
      speed.commitEdit();
      double px = Double.parseDouble(x.getText().trim());
      double py = Double.parseDouble(y.getText().trim());
      double angle = Double.parseDouble(yaw.getText().trim());
      if (!Double.isFinite(px) || !Double.isFinite(py) || !Double.isFinite(angle)) {
        throw new NumberFormatException();
      }
      send(px + "," + py + "," + angle + "," + speed.getValue());
    } catch (NumberFormatException | java.text.ParseException ex) {
      status.setText("  Enter finite X, Y, yaw and a whole speed percentage.");
    }
  }

  private void send(String payload) {
    if (ticket.isEmpty() || !pending.isEmpty() || !((IRemote) table).isConnected()) return;
    pending = ticket;
    move.setEnabled(false);
    cancel.setEnabled(false);
    table.putString("Request", ticket + ":" + payload);
    status.setText("  Waiting for robot");
  }

  private void hidePanel() {
    ticket = last = pending = "";
    move.setEnabled(false);
    cancel.setEnabled(false);
    setVisible(false);
  }

  private void refresh() {
    if (table == null) return;
    String[] data = table.getStringArray("Panel", new String[0]);
    if (!((IRemote) table).isConnected() || data.length != 10) {
      hidePanel();
      return;
    }
    String id = data[0] + "/" + data[1];
    long now = System.nanoTime();
    if (last.equals(id)) {
      if (now - lastUpdate > 1_000_000_000L) hidePanel();
      return;
    }
    boolean first = last.isEmpty();
    last = id;
    lastUpdate = now;
    if (first) return;
    ticket = data[1];
    if (!pending.equals(ticket)) pending = "";
    reference = Double.parseDouble(data[7]);
    rotationReference = Double.parseDouble(data[8]);
    if (!initialized) {
      speed.setValue(Integer.parseInt(data[9]));
      initialized = true;
    }
    showLimit();
    boolean moving = data[4].equals("moving");
    boolean ready = !ticket.isEmpty() && pending.isEmpty();
    move.setEnabled(ready && !moving);
    cancel.setEnabled(ready && moving);
    x.setEditable(!moving);
    y.setEditable(!moving);
    yaw.setEditable(!moving);
    speed.setEnabled(!moving);
    current.setText("  Robot center    " + data[2]);
    target.setText("  Target    " + (data[5].isEmpty() ? "Enter field coordinates above" : data[5]));
    error.setText("  Remaining    " + data[6]);
    status.setText("  " + (pending.isEmpty() ? data[3] : "Waiting for robot"));
    setVisible(true);
  }

  @Override public void addNotify() {
    super.addNotify();
    timer.start();
  }

  @Override public void removeNotify() {
    timer.stop();
    hidePanel();
    super.removeNotify();
  }

  @Override public void propertyChanged(Property property) {}
}

package team999.dashboard;

import edu.wpi.first.smartdashboard.gui.StaticWidget;
import edu.wpi.first.smartdashboard.properties.Property;
import edu.wpi.first.smartdashboard.robot.Robot;
import edu.wpi.first.wpilibj.tables.IRemote;
import edu.wpi.first.wpilibj.tables.ITable;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;

/** Installed in SmartDashboard/extensions on the laptop, outside the robot source tree. */
public final class WheelCalibrationWidget extends StaticWidget {
  public static final String NAME = "Team 999 Wheel Calibration";
  private static final Color NAVY = new Color(0x142e45);
  private static final Color TEAL = new Color(0x006954);
  private static final Color AMBER = new Color(0x985300);
  private static final Color RED = new Color(0xa12f28);
  private static final Color PAPER = new Color(0xf1f5f8);
  private static final String[] MODULES = {"Front left", "Front right", "Rear left", "Rear right"};
  private final JLabel status = label("", 17, NAVY);
  private final JLabel note = label("", 13, NAVY);
  private final JLabel[] devices = new JLabel[12];
  private final JTextField[] offsets = new JTextField[4];
  private final JButton capture = new JButton("Calibrate Angles");
  private final JButton reset = new JButton("Recalibrate");
  private final Timer timer = new Timer(100, event -> refresh());
  private ITable table;
  private String token = "", last = "";
  private long lastUpdate;

  private static JLabel label(String text, int size, Color color) {
    JLabel label = new JLabel(text);
    label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
    label.setForeground(color);
    return label;
  }

  @Override public void init() {
    table = Robot.getTable("Team999/WheelCalibration");
    setVisible(false);
    setLayout(new BorderLayout(0, 9));
    setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(NAVY), BorderFactory.createEmptyBorder(12, 16, 12, 16)));
    setOpaque(true);
    setBackground(Color.WHITE);
    JPanel header = new JPanel(new BorderLayout());
    header.setBackground(NAVY);
    header.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
    header.add(label("Wheel Angle Calibration", 19, Color.WHITE), BorderLayout.WEST);
    header.add(label("TEAM 999    /    TEST", 13, new Color(0x91e5d0)), BorderLayout.EAST);
    add(header, BorderLayout.NORTH);

    JPanel body = new JPanel(new BorderLayout(0, 5));
    body.setOpaque(false);
    body.add(status, BorderLayout.NORTH);
    JPanel grid = new JPanel(new GridBagLayout());
    grid.setOpaque(false);
    String[] headings = {"MODULE", "DRIVE", "TURN", "CANCODER", "OFFSET  /  ROTATIONS"};
    for (int i = 0; i < headings.length; i++) cell(grid, label(headings[i], 12, NAVY), i, 0);
    for (int i = 0; i < 4; i++) {
      cell(grid, label("MOD " + i + "   " + MODULES[i], 14, NAVY), 0, i + 1);
      for (int k = 0; k < 3; k++) {
        JLabel device = devices[3 * i + k] = label("", 13, NAVY);
        cell(grid, device, k + 1, i + 1);
      }
      JTextField value = offsets[i] = new JTextField();
      value.setEditable(false);
      value.setForeground(NAVY);
      value.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
      value.setHorizontalAlignment(JTextField.RIGHT);
      value.setToolTipText("MOD " + i + " replacement offset. Select and press Ctrl+C.");
      value.addMouseListener(new MouseAdapter() {
        @Override public void mouseClicked(MouseEvent e) { value.selectAll(); }
      });
      cell(grid, value, 4, i + 1);
    }
    body.add(grid, BorderLayout.CENTER);
    body.add(note, BorderLayout.SOUTH);
    add(body, BorderLayout.CENTER);
    JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
    buttons.setOpaque(false);
    for (JButton button : new JButton[]{capture, reset}) {
      button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
      button.setPreferredSize(new Dimension(160, 36));
      button.setEnabled(false);
      buttons.add(button);
    }
    capture.addActionListener(e -> send("CAPTURE"));
    reset.addActionListener(e -> send("RESET"));
    add(buttons, BorderLayout.SOUTH);
    setPreferredSize(new Dimension(932, 365));
  }

  private void cell(JPanel grid, JComponent component, int x, int y) {
    int width = new int[]{162, 162, 162, 202, 196}[x];
    component.setPreferredSize(new Dimension(width, y == 0 ? 24 : 36));
    component.setMinimumSize(new Dimension(0, 26));
    component.setOpaque(true);
    component.setBackground(y % 2 == 0 ? PAPER : Color.WHITE);
    component.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
    GridBagConstraints c = new GridBagConstraints();
    c.gridx = x;
    c.gridy = y;
    c.fill = GridBagConstraints.BOTH;
    c.weightx = width;
    c.weighty = 1;
    grid.add(component, c);
  }

  @Override public void addNotify() {
    super.addNotify();
    timer.start();
  }

  @Override public void removeNotify() {
    timer.stop();
    super.removeNotify();
  }

  private void send(String action) {
    if (!token.isEmpty() && ((IRemote) table).isConnected()) table.putString("Request", action + ":" + token);
  }

  private void refresh() {
    if (table == null) return;
    String[] data = table.getStringArray("Panel", new String[0]);
    if (!((IRemote) table).isConnected() || data.length != 20) {
      hidePanel();
      return;
    }
    // The heartbeat also prevents a retained frame from showing up after a disconnect.
    String id = data[1] + "/" + data[0];
    if (id.equals(last)) {
      if (System.nanoTime() - lastUpdate > 750_000_000L) hidePanel();
      return;
    }
    boolean first = last.isEmpty();
    last = id;
    lastUpdate = System.nanoTime();
    if (first) return;
    render(data);
  }

  private void hidePanel() {
    token = last = "";
    setVisible(false);
    capture.setEnabled(false);
    reset.setEnabled(false);
  }

  private void render(String[] data) {
    String state = data[2];
    token = data[1];
    capture.setEnabled(state.equals("READY"));
    reset.setEnabled(state.equals("FROZEN"));
    boolean warning = false;
    for (int i = 0; i < 4; i++) {
      for (int k = 0; k < 3; k++) {
        JLabel device = devices[3 * i + k];
        String text = data[4 + 4 * i + k];
        boolean warn = text.contains("WARN");
        warning |= warn;
        device.setText(text);
        device.setToolTipText(text);
        device.setForeground(text.endsWith(" OK") ? TEAL : warn ? AMBER : RED);
      }
      String offset = data[7 + 4 * i];
      if (!offset.equals(offsets[i].getText())) offsets[i].setText(offset);
    }
    status.setForeground(NAVY);
    note.setText("Align the wheels forward before capture. Leave Driver Station disabled.");
    switch (state) {
      case "READY":
        status.setForeground(warning ? AMBER : TEAL);
        status.setText("Ready for wheel calibration" + (warning ? "   /   Motor warning" : ""));
        break;
      case "SAMPLING":
        status.setText("Reading absolute angles     " + data[3]);
        note.setText("Keep the wheels still until the four offsets appear.");
        break;
      case "FROZEN":
        status.setForeground(TEAL);
        status.setText("Calibration complete    /    Values frozen");
        note.setText("Click an offset and press Ctrl+C. Recalibrate clears all four values. A robot restart also clears them.");
        break;
      case "ENABLED":
        status.setForeground(AMBER);
        status.setText("Test enabled    /    Disable to calibrate");
        note.setText("The drivetrain is reserved for calibration. Both buttons are inactive while enabled.");
        break;
      default:
        status.setForeground(RED);
        status.setText("Not ready for wheel calibration");
        note.setText("Check the red device entries. Hover over a device for its full message.");
    }
    setVisible(true);
  }

  @Override public void propertyChanged(Property property) {}
}

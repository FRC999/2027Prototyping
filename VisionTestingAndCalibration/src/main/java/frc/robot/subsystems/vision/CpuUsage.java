package frc.robot.subsystems.vision;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import frc.robot.Constants.VisionConstants;

/** Lower-priority sampling off the robot loop. Percentages are of total machine capacity. */
final class CpuUsage {
  record Sample(double systemPercent, double processPercent) {}
  private static final Sample UNAVAILABLE = new Sample(Double.NaN, Double.NaN);
  private volatile Sample latest = UNAVAILABLE;
  private Counters previous;

  Sample latest() { return latest; }

  void start() {
    Thread sampler = new Thread(() -> {
      while (!Thread.currentThread().isInterrupted()) {
        try {
          latest = Files.isReadable(Path.of("/proc/stat")) ? readLinux() : Desktop.read();
        } catch (IOException | RuntimeException | LinkageError failure) {
          previous = null;
          latest = UNAVAILABLE;
        }
        try {
          Thread.sleep(VisionConstants.CPU_SAMPLE_PERIOD_MS);
        } catch (InterruptedException end) {
          return;
        }
      }
    }, "Vision CPU statistics");
    sampler.setDaemon(true);
    sampler.setPriority(Thread.MIN_PRIORITY);
    sampler.start();
  }

  private Sample readLinux() throws IOException {
    try (var system = Files.newBufferedReader(Path.of("/proc/stat"));
         var process = Files.newBufferedReader(Path.of("/proc/self/stat"))) {
      var next = Counters.parse(system.readLine(), process.readLine());
      var sample = next.since(previous);
      previous = next;
      return sample;
    }
  }

  record Counters(long total, long idle, long process) {
    static Counters parse(String cpuLine, String processLine) {
      // Linux /proc/stat fields user through steal. Guest times are already in user/nice.
      String[] cpu = cpuLine.trim().split("\\s+");
      long total = 0;
      for (int i = 1; i <= 8; i++) total += Long.parseLong(cpu[i]);
      long idle = Long.parseLong(cpu[4]) + Long.parseLong(cpu[5]);
      // After the parenthesized command, token 0 is field 3. utime/stime are fields 14/15.
      String[] proc = processLine.substring(processLine.lastIndexOf(')') + 1).trim().split("\\s+");
      return new Counters(total, idle, Long.parseLong(proc[11]) + Long.parseLong(proc[12]));
    }

    Sample since(Counters prev) {
      if (prev == null || total <= prev.total) return UNAVAILABLE;
      double ticks = total - prev.total;
      return new Sample(100 * (ticks - (idle - prev.idle)) / ticks,
          100 * (process - prev.process) / ticks);
    }
  }

  // Keep optional JDK management dependencies out of the roboRIO path.
  private static final class Desktop {
    static Sample read() {
      var bean = (com.sun.management.OperatingSystemMXBean)
          java.lang.management.ManagementFactory.getOperatingSystemMXBean();
      double system = bean.getCpuLoad(), process = bean.getProcessCpuLoad();
      return new Sample(system < 0 ? Double.NaN : system * 100,
          process < 0 ? Double.NaN : process * 100);
    }
  }
}

package cloudsimds.workloads;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.cloudbus.cloudsim.UtilizationModel;
import org.cloudbus.cloudsim.UtilizationModelPlanetLabInMemory;

/**
 * PlanetLab input for Shaden M. Alismail's LACE, Chapter 4, section 4.5.
 *
 * @author Shaden M. Alismail
 */
public final class PlanetLabWorkload {
    public static final int INTERVAL = 300;
    public static final int SAMPLES = 288;
    public static final int DAY = INTERVAL * SAMPLES;

    public static List<Path> select(Path root, String days, int count) throws IOException {
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Use the selected dates and never replay a trace to fill a batch.
        var paths = new LinkedHashSet<Path>();
        for (String day : days.split(",", -1)) {
            if (!day.matches("[0-9]{8}") || !Files.isDirectory(root.resolve(day))) {
                throw new IllegalArgumentException("Unknown PlanetLab day: " + day);
            }
            try (var files = Files.list(root.resolve(day))) {
                files.filter(Files::isRegularFile).sorted().forEach(paths::add);
            }
        }
        if (count <= 0 || count > paths.size()) {
            throw new IllegalArgumentException("Requested " + count + " VMs for "
                    + paths.size() + " distinct trace files. Supply enough dates.");
        }
        return new ArrayList<>(paths).subList(0, count);
    }

    public static UtilizationModel read(Path file) throws IOException {
        var lines = Files.readAllLines(file);
        if (lines.size() != SAMPLES) throw new IOException("Expected 288 samples: " + file);
        for (String line : lines) {
            int percent = Integer.parseInt(line);
            if (percent < 0 || percent > 100) throw new IOException("Invalid CPU sample: " + file);
        }
        var trace = new UtilizationModelPlanetLabInMemory(file.toString(), INTERVAL);
        return time -> trace.getUtilization(Math.min(time, DAY));
    }
}

package pszerszenowicz.gnssmonitor.ui;

import pszerszenowicz.gnssmonitor.monitoring.MeasurementSample;

import javax.swing.*;
import java.awt.*;
import java.util.Locale;

public class MeasurementConsolePanel extends JPanel {

    private final JTextArea console = new JTextArea();

    public MeasurementConsolePanel() {
        super(new BorderLayout());

        console.setEditable(false);
        console.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        add(new JScrollPane(console), BorderLayout.CENTER);
    }

    public void addSample(MeasurementSample sample) {
        String position;

        if (sample.hasPosition()) {
            position = String.format(
                    Locale.ROOT,
                    "lat=%.7f  lon=%.7f  odległość=%.2f m",
                    sample.position().latitude(),
                    sample.position().longitude(),
                    sample.distanceMeters()
            );
        } else {
            position = "brak fixa";
        }

        console.append(String.format(
                Locale.ROOT,
                "#%d  iTOW=%d ms  %s  deviation=%s  jamInd=%s%n",
                sample.sampleNumber(),
                sample.gpsTimeOfWeekMillis(),
                position,
                display(sample.positionDeviationIndicator()),
                display(sample.jamInd())
        ));
    }

    public void clear() {
        console.setText("");
    }

    private static String display(Integer value) {
        return value == null ? "—" : value.toString();
    }
}
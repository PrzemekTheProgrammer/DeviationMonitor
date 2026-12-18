package pszerszenowicz.gnssmonitor.ui;

import com.fazecast.jSerialComm.SerialPort;
import pszerszenowicz.calibration.CalibrationResult;
import pszerszenowicz.calibration.PositionCalibrator;
import pszerszenowicz.calibration.ReferenceSample;
import pszerszenowicz.csv.ReferenceCsvImporter;
import pszerszenowicz.gnssmonitor.monitoring.MeasurementProcessor;
import pszerszenowicz.gnssmonitor.monitoring.MeasurementSample;
import pszerszenowicz.gnssmonitor.ublox.UbloxConnection;
import pszerszenowicz.gnssmonitor.ublox.UbxFrame;
import pszerszenowicz.gnssmonitor.ublox.UbxFrameReader;
import pszerszenowicz.position.GeoPosition;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public class GnssMonitorFrame extends JFrame {

    private final ReferenceCsvImporter importer = new ReferenceCsvImporter();
    private final PositionCalibrator calibrator = new PositionCalibrator();
    private final List<MeasurementSample> history = new ArrayList<>();

    private final JTabbedPane tabs = new JTabbedPane();
    private final MeasurementConsolePanel console = new MeasurementConsolePanel();
    private final MeasurementChartPanel charts = new MeasurementChartPanel();

    private final JButton loadButton = new JButton("Wczytaj plik CSV");
    private final JComboBox<String> ports = new JComboBox<>();
    private final JButton refreshButton = new JButton("Odśwież porty");
    private final JButton connectButton = new JButton("Połącz");
    private final JButton disconnectButton = new JButton("Rozłącz");

    private final JLabel calibrationLabel = new JLabel("Brak kalibracji.");
    private final JLabel statusLabel = new JLabel("Wczytaj plik referencyjny CSV.");

    private CalibrationResult calibration;
    private ReceiverWorker receiver;
    private boolean loadingCsv;

    public GnssMonitorFrame() {
        super("Monitor GNSS");

        ports.setEditable(true);
        ports.setPrototypeDisplayValue("COM00000");

        tabs.addTab("Kalibracja", createCalibrationPanel());
        tabs.addTab("Konsola", console);
        tabs.addTab("Wykresy i statystyki", charts);
        setContentPane(tabs);

        loadButton.addActionListener(e -> chooseCsv());
        refreshButton.addActionListener(e -> refreshPorts());
        connectButton.addActionListener(e -> connect());
        disconnectButton.addActionListener(e -> stopReceiver("Rozłączono port."));

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopReceiver("Zamykanie aplikacji.");
            }
        });

        updateControls();
        setSize(950, 600);
        setLocationRelativeTo(null);
    }

    private JPanel createCalibrationPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        panel.add(row(loadButton));
        panel.add(row(calibrationLabel));
        panel.add(row(new JLabel("Port odbiornika:"), ports, refreshButton,
                connectButton, disconnectButton));
        panel.add(row(statusLabel));
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private static JPanel row(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (Component component : components) {
            row.add(component);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private void updateControls() {
        boolean idle = receiver == null && !loadingCsv;
        boolean canConnect = idle && calibration != null;
        boolean hasSamples = receiver != null
                && !receiver.stopping && !history.isEmpty();

        loadButton.setEnabled(idle);
        ports.setEnabled(canConnect);
        refreshButton.setEnabled(canConnect);
        connectButton.setEnabled(canConnect);
        disconnectButton.setEnabled(receiver != null && !receiver.stopping);
        tabs.setEnabledAt(1, hasSamples);
        tabs.setEnabledAt(2, hasSamples);
    }

    private void chooseCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Pliki CSV", "csv"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path path = chooser.getSelectedFile().toPath();
        loadingCsv = true;
        statusLabel.setText("Wczytywanie danych i obliczanie kalibracji…");
        updateControls();

        new SwingWorker<CalibrationResult, Void>() {
            @Override
            protected CalibrationResult doInBackground() throws Exception {
                return calibrator.calibrate(importer.read(path));
            }
            @Override
            protected void done() {
                try {
                    // Zastąp poprzednią kalibrację dopiero po udanym odczycie.
                    calibration = get();
                    calibrationLabel.setText(String.format(
                            Locale.getDefault(),
                            "%s   |   lat: %.7f   lon: %.7f   |   próg: %.2f m",
                            path.getFileName(),
                            calibration.referencePoint().latitude(),
                            calibration.referencePoint().longitude(),
                            calibration.thresholdMeters()
                    ));
                    refreshPorts();
                    statusLabel.setText("Kalibracja gotowa. Wybierz port lub wpisz jego nazwę.");
                } catch (ExecutionException ex) {
                    statusLabel.setText("Błąd kalibracji: " + ex.getCause().getMessage());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Przerwano kalibrację.");
                } finally {
                    loadingCsv = false;
                    updateControls();
                }
            }
        }.execute();
    }

    private void refreshPorts() {
        Object previous = ports.getEditor().getItem();
        String selected = previous == null ? "" : previous.toString().trim();

        ports.removeAllItems();
        String preferred = null;
        boolean previousDetected = false;

        for (SerialPort port : SerialPort.getCommPorts()) {
            String name = port.getSystemPortName();
            ports.addItem(name);

            if (name.equalsIgnoreCase(selected)) {
                previousDetected = true;
            }
            if (preferred == null && port.getVendorID() == 0x1546) {
                preferred = name;
            }
        }

        if (previousDetected) {
            ports.setSelectedItem(selected);
        } else if (preferred != null) {
            ports.setSelectedItem(preferred);
        } else if (!selected.isEmpty()) {
            ports.setSelectedItem(selected);
        }
    }

    private void connect() {
        Object value = ports.getEditor().getItem();
        String name = value == null ? "" : value.toString().trim();

        if (name.isEmpty()) {
            statusLabel.setText("Wybierz port z listy albo wpisz jego nazwę, np. COM3.");
            return;
        }

        receiver = new ReceiverWorker(name, calibration);
        statusLabel.setText("Otwieranie portu " + name + "…");
        updateControls();
        receiver.execute();
    }

    private void acceptSample(MeasurementSample sample) {
        boolean firstSample = history.isEmpty();

        history.add(sample);
        console.addSample(sample);
        charts.addSample(sample);

        if (firstSample) {
            statusLabel.setText("Trwa odbiór z " + receiver.portName + ".");
            updateControls();
        }
    }

    private void clearSession() {
        tabs.setSelectedIndex(0);
        history.clear();
        console.clear();
        charts.clear();
    }

    private void stopReceiver(String message) {
        if (receiver == null || receiver.stopping) {
            return;
        }

        receiver.requestStop(message);
        clearSession();
        statusLabel.setText(message);
        updateControls();
    }

    private final class ReceiverWorker extends SwingWorker<Void, MeasurementSample> {

        private final String portName;
        private final CalibrationResult sessionCalibration;

        private volatile UbloxConnection connection;
        private volatile boolean stopping;
        private String stopMessage;

        private ReceiverWorker(String portName, CalibrationResult sessionCalibration) {
            this.portName = portName;
            this.sessionCalibration = sessionCalibration;
        }

        @Override
        protected Void doInBackground() throws IOException {
            try (UbloxConnection opened = UbloxConnection.open(portName)) {
                connection = opened;

                if (stopping) {
                    return null;
                }

                opened.onDisconnect(() -> SwingUtilities.invokeLater(() -> {
                    if (receiver == this) {
                        stopReceiver("Odłączono odbiornik USB.");
                    }
                }));

                connection.enableMeasurementMessages();

                SwingUtilities.invokeLater(() -> {
                    if (receiver == this && !stopping && history.isEmpty()) {
                        statusLabel.setText(
                                "Otwarto " + portName + ". Oczekiwanie na pierwszą próbkę NAV-PVT…"
                        );
                    }
                });

                UbxFrameReader reader = new UbxFrameReader(opened.getInputStream());
                MeasurementProcessor processor = new MeasurementProcessor(
                        sessionCalibration, sample -> publish(sample)
                );

                while (!stopping) {
                    UbxFrame frame = reader.readNext();
                    if (frame == null) {
                        break;
                    }
                    processor.process(frame);
                }
            } finally {
                connection = null;
            }

            return null;
        }

        // SwingWorker wywołuje process() na wątku Swinga.
        @Override
        protected void process(List<MeasurementSample> samples) {
            if (receiver == this && !stopping) {
                samples.forEach(GnssMonitorFrame.this::acceptSample);
            }
        }

        private void requestStop(String message) {
            stopMessage = message;
            stopping = true;

            UbloxConnection opened = connection;
            if (opened != null) {
                Thread.ofPlatform().daemon().start(() -> {
                    try {
                        opened.close();
                    } catch (IOException ex) {
                        SwingUtilities.invokeLater(() -> {
                            if (receiver == this) {
                                statusLabel.setText("Błąd zamykania portu: " + ex.getMessage());
                            }
                        });
                    }
                });
            }
        }

        @Override
        protected void done() {
            if (receiver != this) {
                return;
            }

            String message = stopping ? stopMessage : "Zakończono odbiór z " + portName + ".";
            try {
                get();
            } catch (ExecutionException ex) {
                if (!stopping) {
                    message = "Błąd połączenia: " + ex.getCause().getMessage();
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                message = "Przerwano odbiór.";
            }

            receiver = null;
            clearSession();
            statusLabel.setText(message);
            updateControls();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GnssMonitorFrame().setVisible(true));
    }
}
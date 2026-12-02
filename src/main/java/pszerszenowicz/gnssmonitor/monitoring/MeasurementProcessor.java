package pszerszenowicz.gnssmonitor.monitoring;

import pszerszenowicz.calibration.CalibrationResult;
import pszerszenowicz.gnssmonitor.ublox.UbxFrame;
import pszerszenowicz.position.GeoPosition;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class MeasurementProcessor {

    private static final int CLASS_NAV = 0x01;
    private static final int ID_NAV_PVT = 0x07;

    private static final int CLASS_MON = 0x0A;
    private static final int ID_MON_HW = 0x09;

    private final CalibrationResult calibration;
    private final Consumer<MeasurementSample> onSample;

    private static final long MAX_JAM_IND_AGE_NANOS =
            TimeUnit.SECONDS.toNanos(1);

    private Integer pendingJamInd;
    private long jamIndReceivedAtNanos;

    private long sampleNumber;

    public MeasurementProcessor(CalibrationResult calibration,
                                Consumer<MeasurementSample> onSample) {
        this.calibration = calibration;
        this.onSample = onSample;
    }

    public void process(UbxFrame frame) {
        if (frame.messageClass() == CLASS_NAV && frame.messageId() == ID_NAV_PVT) {
            processNavPvt(frame.payload());
        } else if (frame.messageClass() == CLASS_MON && frame.messageId() == ID_MON_HW) {
            processMonHw(frame.payload());
        }
    }

    private void processNavPvt(byte[] payload) {
        // Dwie spotykane długości NAV-PVT. Używane pola mają te same pozycje.
        if (payload.length != 84 && payload.length != 92) {
            return;
        }

        ByteBuffer data = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN);

        long gpsTimeOfWeekMillis = Integer.toUnsignedLong(data.getInt(0));
        int fixType = Byte.toUnsignedInt(data.get(20));
        boolean fixOk = (data.get(21) & 0x01) != 0;

        // 2 = fix 2D, 3 = fix 3D, 4 = GNSS wspomagany nawigacją zliczeniową.
        boolean hasPosition = fixOk && (fixType == 2 || fixType == 3 || fixType == 4);

        sampleNumber++;
        Integer jamInd = takeJamInd();

        if (!hasPosition) {
            onSample.accept(new MeasurementSample(
                    sampleNumber, gpsTimeOfWeekMillis, null, null, null, jamInd
            ));
            return;
        }

        double longitude = data.getInt(24) * 1e-7;
        double latitude = data.getInt(28) * 1e-7;

        GeoPosition position = new GeoPosition(latitude, longitude);
        double distanceMeters = position.distanceMetersTo(calibration.referencePoint());
        int indicator = calculateIndicator(distanceMeters, calibration.thresholdMeters());

        onSample.accept(new MeasurementSample(
                sampleNumber, gpsTimeOfWeekMillis, position, distanceMeters, indicator, jamInd
        ));
    }

    static int calculateIndicator(double distanceMeters, double thresholdMeters) {
        double excessMeters = Math.max(0.0, distanceMeters - thresholdMeters);
        return (int) Math.min(excessMeters, 255.0);
    }

    private void processMonHw(byte[] payload) {
        if (payload.length == 60) {
            pendingJamInd = Byte.toUnsignedInt(payload[45]);
            jamIndReceivedAtNanos = System.nanoTime();
        }
    }

    private Integer takeJamInd() {
        Integer value = pendingJamInd;
        pendingJamInd = null;

        if (value == null) {
            return null;
        }

        long ageNanos = System.nanoTime() - jamIndReceivedAtNanos;
        return ageNanos <= MAX_JAM_IND_AGE_NANOS ? value : null;
    }
}
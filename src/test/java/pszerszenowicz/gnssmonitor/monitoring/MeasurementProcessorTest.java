package pszerszenowicz.gnssmonitor.monitoring;

import org.junit.jupiter.api.Test;
import pszerszenowicz.calibration.CalibrationResult;
import pszerszenowicz.gnssmonitor.ublox.UbxFrame;
import pszerszenowicz.position.GeoPosition;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeasurementProcessorTest {

    @Test
    void shouldCalculateIndicatorOnlyForValidPosition() {
        CalibrationResult calibration = new CalibrationResult(
                new GeoPosition(52.0, 19.0), 10.0
        );

        List<MeasurementSample> samples = new ArrayList<>();
        MeasurementProcessor processor =
                new MeasurementProcessor(calibration, samples::add);

        ByteBuffer data = ByteBuffer.allocate(92).order(ByteOrder.LITTLE_ENDIAN);
        data.putInt(0, 1000);
        data.put(20, (byte) 3);             // fix 3D
        data.put(21, (byte) 1);             // gnssFixOK
        data.putInt(24, 190_000_000);       // 19.0000°
        data.putInt(28, 520_002_000);       // 52.0002°
        processor.process(new UbxFrame(0x01, 0x07, data.array()));

        byte[] diagnostic = new byte[60];
        diagnostic[45] = (byte) 200;
        processor.process(new UbxFrame(0x0A, 0x09, diagnostic));

        data.putInt(0, 2000);
        data.put(21, (byte) 0);             // odbiornik unieważnił fix
        processor.process(new UbxFrame(0x01, 0x07, data.array()));

        assertEquals(2, samples.size());

        MeasurementSample first = samples.get(0);
        assertEquals(1L, first.sampleNumber());
        assertEquals(22.239, first.distanceMeters(), 0.001);
        assertEquals(12, first.positionDeviationIndicator().intValue());
        assertNull(first.jamInd());

        MeasurementSample second = samples.get(1);
        assertEquals(2L, second.sampleNumber());
        assertEquals(2000L, second.gpsTimeOfWeekMillis());
        assertFalse(second.hasPosition());
        assertNull(second.distanceMeters());
        assertNull(second.positionDeviationIndicator());
        assertEquals(200,second.jamInd());
    }

    @Test
    void shouldCountFullMetersAboveThresholdAndSaturateAt255() {
        assertEquals(0, MeasurementProcessor.calculateIndicator(9.0, 10.0));
        assertEquals(0, MeasurementProcessor.calculateIndicator(10.0, 10.0));
        assertEquals(0, MeasurementProcessor.calculateIndicator(10.9, 10.0));
        assertEquals(1, MeasurementProcessor.calculateIndicator(11.0, 10.0));
        assertEquals(254, MeasurementProcessor.calculateIndicator(264.9, 10.0));
        assertEquals(255, MeasurementProcessor.calculateIndicator(265.0, 10.0));
        assertEquals(255, MeasurementProcessor.calculateIndicator(5000.0, 10.0));
    }
}
package pszerszenowicz.gnssmonitor.ublox;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HexFormat;

public final class UbloxConnection implements AutoCloseable {

    private static final byte[] ENABLE_NAV_PVT =
            HexFormat.of().parseHex("B562060103000107011351");

    // UBX-CFG-MSG: włącz MON-HW na aktualnym porcie, rate = 1.
    private static final byte[] ENABLE_MON_HW =
            HexFormat.of().parseHex("B562060103000A09011E70");

    private final SerialPort port;

    private UbloxConnection(SerialPort port) {
        this.port = port;
    }

    public static UbloxConnection open(String portName) throws IOException {
        SerialPort port = SerialPort.getCommPort(portName);
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 0, 0);

        if (!port.openPort()) {
            throw new IOException("Nie udało się otworzyć portu " + portName);
        }

        return new UbloxConnection(port);
    }

    public InputStream getInputStream() {
        return port.getInputStream();
    }

    public void onDisconnect(Runnable action) throws IOException {
        boolean registered = port.addDataListener(new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_PORT_DISCONNECTED;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                action.run();
            }
        });

        if (!registered) {
            throw new IOException("Nie udało się włączyć wykrywania odłączenia USB.");
        }
    }

    @Override
    public synchronized void close() throws IOException {
        if (port.isOpen() && !port.closePort()) {
            throw new IOException(
                    "Nie udało się zamknąć portu " + port.getSystemPortName()
            );
        }
    }

    public void enableMeasurementMessages() throws IOException {
        OutputStream output = port.getOutputStream();
        output.write(ENABLE_NAV_PVT);
        output.write(ENABLE_MON_HW);
    }
}
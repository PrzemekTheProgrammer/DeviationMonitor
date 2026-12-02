package pszerszenowicz.gnssmonitor.ublox;

import com.fazecast.jSerialComm.SerialPort;

import java.io.IOException;
import java.io.InputStream;

public final class UbloxConnection implements AutoCloseable {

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

    @Override
    public void close() throws IOException {
        if (port.isOpen() && !port.closePort()) {
            throw new IOException(
                    "Nie udało się zamknąć portu " + port.getSystemPortName()
            );
        }
    }
}
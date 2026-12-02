package pszerszenowicz.gnssmonitor.ublox;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class UbxFrameReader {

    private static final int SYNC_1 = 0xB5;
    private static final int SYNC_2 = 0x62;

    // 4 bajty nagłówka, do 65 535 bajtów danych i 2 bajty sumy.
    private static final int MAX_BYTES_AFTER_SYNC = 4 + 65_535 + 2;

    private final DataInputStream input;

    public UbxFrameReader(InputStream input) {
        this.input = new DataInputStream(new BufferedInputStream(input));
    }

    public UbxFrame readNext() throws IOException {
        while (findFrameStart()) {
            input.mark(MAX_BYTES_AFTER_SYNC);

            byte[] header = new byte[4];
            input.readFully(header);

            int messageClass = Byte.toUnsignedInt(header[0]);
            int messageId = Byte.toUnsignedInt(header[1]);
            int lengthLow = Byte.toUnsignedInt(header[2]);
            int lengthHigh = Byte.toUnsignedInt(header[3]);
            int payloadLength = lengthLow + (lengthHigh << 8);

            byte[] payload = new byte[payloadLength];
            input.readFully(payload);

            int receivedChecksumA = input.readUnsignedByte();
            int receivedChecksumB = input.readUnsignedByte();

            if (hasValidChecksum(header, payload, receivedChecksumA, receivedChecksumB)) {
                return new UbxFrame(messageClass, messageId, payload);
            }

            // Błędna długość mogła spowodować wczytanie początku kolejnej ramki.
            input.reset();
        }

        return null;
    }

    private boolean findFrameStart() throws IOException {
        int previous = -1;
        int current;

        while ((current = input.read()) != -1) {
            if (previous == SYNC_1 && current == SYNC_2) {
                return true;
            }
            previous = current;
        }

        return false;
    }

    private static boolean hasValidChecksum(byte[] header, byte[] payload,
                                            int receivedA, int receivedB) {
        int checksumA = 0;
        int checksumB = 0;

        for (byte value : header) {
            checksumA = (checksumA + Byte.toUnsignedInt(value)) & 0xFF;
            checksumB = (checksumB + checksumA) & 0xFF;
        }

        for (byte value : payload) {
            checksumA = (checksumA + Byte.toUnsignedInt(value)) & 0xFF;
            checksumB = (checksumB + checksumA) & 0xFF;
        }

        return checksumA == receivedA && checksumB == receivedB;
    }
}
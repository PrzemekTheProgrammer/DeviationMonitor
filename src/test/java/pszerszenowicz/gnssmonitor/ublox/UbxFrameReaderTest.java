package pszerszenowicz.gnssmonitor.ublox;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class UbxFrameReaderTest {

    @Test
    void shouldSkipUnrelatedBytesAndCorruptedFrame() throws IOException {
        HexFormat hex = HexFormat.ofDelimiter(" ");

        byte[] bytes = hex.parseHex(
                "24 47 4E 0D 0A " +                  // obce bajty przed ramką
                        "B5 62 05 01 02 00 06 01 0F 00 " +   // błędne CK_B
                        "B5 62 05 01 02 00 06 01 0F 38"      // poprawna ramka
        );

        UbxFrameReader reader = new UbxFrameReader(new ByteArrayInputStream(bytes));

        UbxFrame frame = reader.readNext();

        assertNotNull(frame);
        assertEquals(0x05, frame.messageClass());
        assertEquals(0x01, frame.messageId());
        assertArrayEquals(new byte[]{0x06, 0x01}, frame.payload());
        assertNull(reader.readNext());
    }
}
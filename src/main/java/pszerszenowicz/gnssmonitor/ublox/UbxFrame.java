package pszerszenowicz.gnssmonitor.ublox;

public record UbxFrame(int messageClass, int messageId, byte[] payload) {
}
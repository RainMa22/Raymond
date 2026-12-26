package me.rainma22.raymond.ogg;

// Immutable representation of a validated Ogg page (RFC 3533).
public record OggPage(
        int version,
        int headerType,
        long granulePosition,
        int streamSerial,
        long pageSequenceNumber,
        int crcChecksum,
        byte[] segmentTable,
        byte[] body) {
}

package me.rainma22.Raymond.ogg.opus;

// Immutable representation of a single interpreted Ogg Opus packet.
public record OpusPacket(
        int streamSerial,
        long granulePosition,
        long pageSequenceNumber,
        boolean segmentEnded,
        boolean isHeader,
        byte[] data) {
}

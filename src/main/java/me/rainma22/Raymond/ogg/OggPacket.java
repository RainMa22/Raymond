package me.rainma22.Raymond.ogg;

// Immutable representation of a single assembled Ogg packet and its framing metadata.
public record OggPacket(
        int streamSerial,
        long granulePosition,
        long pageSequenceNumber,
        boolean isBos,
        boolean singlePacketOnPage,
        boolean segmentEnded,
        byte[] data) {
}

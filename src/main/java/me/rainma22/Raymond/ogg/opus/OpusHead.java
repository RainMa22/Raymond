package me.rainma22.Raymond.ogg.opus;

import java.util.Arrays;

// Immutable representation of a validated OpusHead packet (RFC 7845 §5.1).
public record OpusHead(
        int version,
        int channelCount,
        int preSkip,
        long inputSampleRate,
        short outputGain,
        int channelMappingFamily,
        int streamCount,
        int coupledStreamCount,
        byte[] channelMapping) {

    public OpusHead {
        // Defensively copy the mapping array on construction.
        channelMapping = Arrays.copyOf(channelMapping, channelMapping.length);
    }

    @Override
    public byte[] channelMapping() {
        // Defensively copy the mapping array on read so callers cannot mutate it.
        return Arrays.copyOf(channelMapping, channelMapping.length);
    }
}

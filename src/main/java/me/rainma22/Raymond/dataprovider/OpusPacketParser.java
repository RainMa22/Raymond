package me.rainma22.Raymond.dataprovider;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import me.rainma22.Raymond.Debug.Debugger;
import me.rainma22.Raymond.ogg.OggPacket;
import me.rainma22.Raymond.ogg.opus.OpusHead;
import me.rainma22.Raymond.ogg.opus.OpusPacket;
import me.rainma22.Raymond.ogg.opus.OpusTags;

/**
 * Parser for Ogg-encapsulated Opus packets compliant with RFC 7845.
 *
 * <p>Consumes {@link OggPacket} instances produced by {@link OggParser}, validates the
 * mandatory {@code OpusHead} and {@code OpusTags} header packets per logical bitstream,
 * and exposes Opus audio packets.
 */
public class OpusPacketParser implements AutoCloseable {

    // 8-byte ASCII magic signature for the Opus identification header (RFC 7845 §5.1).
    private static final byte[] OPUS_HEAD_MAGIC = "OpusHead".getBytes(StandardCharsets.US_ASCII);
    // 8-byte ASCII magic signature for the Opus comment header (RFC 7845 §5.2).
    private static final byte[] OPUS_TAGS_MAGIC = "OpusTags".getBytes(StandardCharsets.US_ASCII);

    // Underlying Ogg container parser responsible for framing, CRCs, and lacing.
    private final OggParser oggParser;
    // Per-logical-bitstream Opus header state indexed by stream serial number.
    private final Map<Integer, OpusStreamState> streams = new HashMap<>();

    public OpusPacketParser(InputStream inputStream) {
        // Wrap the raw InputStream in an OggParser to extract framed Ogg packets.
        this(new OggParser(inputStream));
    }

    public OpusPacketParser(OggParser oggParser) {
        // Reject null parsers immediately.
        if (oggParser == null) {
            throw new IllegalArgumentException("oggParser must not be null");
        }
        // Store the container parser used to pull raw Ogg packets.
        this.oggParser = oggParser;
    }

    public boolean isEndOfFile() {
        // Delegate EOF status directly to the underlying OggParser.
        return oggParser.isEndOfFile();
    }

    /**
     * Reads and interprets the next Ogg Opus packet (including {@code OpusHead} and
     * {@code OpusTags} header packets), or returns {@code null} at EOF.
     */
    public OpusPacket readPacket() throws IOException {
        // Pull the next assembled packet from the Ogg container.
        OggPacket oggPacket = oggParser.readPacket();
        // Propagate EOF to the caller.
        if (oggPacket == null) {
            return null;
        }
        // Interpret the packet according to RFC 7845 header ordering and rules.
        return processPacket(oggPacket);
    }

    /**
     * Reads and returns the next Opus audio packet, transparently parsing and skipping
     * {@code OpusHead} and {@code OpusTags} header packets, or returns {@code null} at EOF.
     */
    public OpusPacket readAudioPacket() throws IOException {
        // Loop until a non-header (audio) packet is found or EOF is reached.
        while (true) {
            // Pull and interpret the next packet.
            OpusPacket packet = readPacket();
            // Propagate EOF to the caller.
            if (packet == null) {
                return null;
            }
            // Skip OpusHead and OpusTags header packets.
            if (packet.isHeader()) {
                continue;
            }
            // Return the Opus audio packet.
            return packet;
        }
    }

    /**
     * Interprets a single {@link OggPacket} according to RFC 7845, updating per-stream
     * header state ({@code OpusHead} / {@code OpusTags}).
     */
    public OpusPacket processPacket(OggPacket oggPacket) {
        // Start fresh Opus state whenever a BOS packet begins a new logical bitstream.
        OpusStreamState state;
        if (oggPacket.isBos()) {
            // Create new state (also handles chained streams reusing the same serial).
            state = new OpusStreamState();
            streams.put(oggPacket.streamSerial(), state);
        } else {
            // Retrieve the existing stream state, or create one if joined mid-stream.
            state = streams.computeIfAbsent(oggPacket.streamSerial(), _ -> new OpusStreamState());
        }

        // Raw packet bytes extracted from the Ogg container.
        byte[] packetData = oggPacket.data();
        // Marks whether this packet is one of the mandatory Opus header packets.
        boolean isHeader = false;

        if (state.headerCount == 0) {
            // RFC 7845 §3 & §5.1: First packet on the BOS page must be OpusHead.
            state.head = parseOpusHead(packetData);
            // Warn if OpusHead did not arrive on a page flagged BOS.
            if (!oggPacket.isBos()) {
                Debugger.getInstance().log(
                        "OpusHead packet did not appear on a BOS page (stream=" + oggPacket.streamSerial() + ")",
                        Debugger.WARNING);
            }
            // Warn if additional packets or continued data share the OpusHead page.
            if (!oggPacket.singlePacketOnPage()) {
                Debugger.getInstance().log(
                        "RFC 7845 §3 violation: OpusHead page must not contain additional packets",
                        Debugger.WARNING);
            }
            // Advance to expecting the OpusTags header packet next.
            state.headerCount = 1;
            isHeader = true;
        } else if (state.headerCount == 1) {
            // RFC 7845 §3 & §5.2: Second packet must be OpusTags.
            if (startsWith(packetData, OPUS_TAGS_MAGIC)) {
                // Parse and store vendor + user comment metadata.
                state.tags = parseOpusTags(packetData);
                // Mark both headers seen.
                state.headerCount = 2;
                isHeader = true;
            } else {
                // Warn on missing OpusTags and treat this packet and subsequent ones as audio.
                Debugger.getInstance().log(
                        "Expected OpusTags header packet in stream " + oggPacket.streamSerial(),
                        Debugger.WARNING);
                state.headerCount = 2;
            }
        }

        // Record that this logical bitstream segment has ended.
        if (oggPacket.segmentEnded()) {
            state.segmentEnded = true;
        }

        // Return the interpreted OpusPacket record.
        return new OpusPacket(
                oggPacket.streamSerial(),
                oggPacket.granulePosition(),
                oggPacket.pageSequenceNumber(),
                oggPacket.segmentEnded(),
                isHeader,
                packetData);
    }

    public Optional<OpusHead> getHead(int streamSerial) {
        // Look up the Opus stream state by serial number.
        OpusStreamState state = streams.get(streamSerial);
        // Return the parsed OpusHead if present, otherwise empty.
        return state == null ? Optional.empty() : Optional.ofNullable(state.head);
    }

    public Optional<OpusTags> getTags(int streamSerial) {
        // Look up the Opus stream state by serial number.
        OpusStreamState state = streams.get(streamSerial);
        // Return the parsed OpusTags if present, otherwise empty.
        return state == null ? Optional.empty() : Optional.ofNullable(state.tags);
    }

    public Map<Integer, OpusHead> getAllHeads() {
        // Collect parsed OpusHead records for every logical bitstream seen so far.
        Map<Integer, OpusHead> result = new HashMap<>();
        // Iterate over all tracked streams.
        for (Map.Entry<Integer, OpusStreamState> entry : streams.entrySet()) {
            // Only include streams whose OpusHead has already been parsed.
            if (entry.getValue().head != null) {
                result.put(entry.getKey(), entry.getValue().head);
            }
        }
        // Return a read-only snapshot so callers cannot mutate internal state.
        return Collections.unmodifiableMap(result);
    }

    /**
     * Parses and validates an Opus identification header ({@code OpusHead}) per RFC 7845 §5.1.
     */
    public static OpusHead parseOpusHead(byte[] data) {
        // OpusHead must be at least 19 bytes long and start with the "OpusHead" magic bytes.
        if (data.length < 19 || !startsWith(data, OPUS_HEAD_MAGIC)) {
            throw new IllegalArgumentException("Invalid OpusHead header: missing magic or shorter than 19 bytes");
        }

        // Read header fields in little-endian byte order per RFC 7845.
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        // Skip the 8-byte "OpusHead" signature.
        buf.position(8);

        // Read unsigned Opus encapsulation version byte.
        int version = buf.get() & 0xFF;
        // RFC 7845 §5.1: High 4 bits represent the major version and MUST be 0.
        if ((version & 0xF0) != 0) {
            throw new IllegalArgumentException("Unsupported OpusHead major version: " + version);
        }

        // Read unsigned output channel count (must be at least 1).
        int channelCount = buf.get() & 0xFF;
        if (channelCount == 0) {
            throw new IllegalArgumentException("Invalid OpusHead channel count: 0");
        }

        // Read unsigned 16-bit pre-skip sample count (at 48 kHz) to discard on decode start.
        int preSkip = buf.getShort() & 0xFFFF;
        // Read unsigned 32-bit original input sample rate (informational only).
        long inputSampleRate = buf.getInt() & 0xFFFFFFFFL;
        // Read signed 16-bit output gain in Q7.8 dB format.
        short outputGain = buf.getShort();
        // Read unsigned channel mapping family byte.
        int channelMappingFamily = buf.get() & 0xFF;

        // Variables to populate from either implied family-0 defaults or explicit mapping table.
        int streamCount;
        int coupledStreamCount;
        byte[] channelMapping;

        if (channelMappingFamily == 0) {
            // RFC 7845 §5.1.1: Family 0 allows only mono (1) or stereo (2).
            if (channelCount > 2) {
                throw new IllegalArgumentException(
                        "Invalid channel count " + channelCount + " for mapping family 0 (must be 1 or 2)");
            }
            // Family 0 omits the channel mapping table, so length must be exactly 19 bytes.
            if (data.length != 19) {
                throw new IllegalArgumentException(
                        "Invalid OpusHead length " + data.length + " for mapping family 0 (expected 19)");
            }
            // Family 0 always uses 1 Opus elementary stream.
            streamCount = 1;
            // Stereo uses 1 coupled stream; mono uses 0.
            coupledStreamCount = (channelCount == 2) ? 1 : 0;
            // Implied output channel mapping: [0] for mono, [0, 1] for stereo.
            channelMapping = (channelCount == 1) ? new byte[]{0} : new byte[]{0, 1};
        } else {
            // Non-zero families append streamCount (1B), coupledCount (1B), and mapping (channelCount B).
            int expectedLength = 21 + channelCount;
            if (data.length < expectedLength) {
                throw new IllegalArgumentException(
                        "Truncated OpusHead mapping table: expected at least "
                                + expectedLength + " bytes, got " + data.length);
            }
            // RFC 7845 §5.1.1: Mapping family 1 (Vorbis order) supports 1..8 channels.
            if (channelMappingFamily == 1 && channelCount > 8) {
                throw new IllegalArgumentException(
                        "Invalid channel count " + channelCount + " for mapping family 1 (must be 1..8)");
            }

            // Read unsigned number of Opus elementary streams (N).
            streamCount = buf.get() & 0xFF;
            // Read unsigned number of coupled (stereo) streams (M).
            coupledStreamCount = buf.get() & 0xFF;
            // There must be at least one elementary stream.
            if (streamCount == 0) {
                throw new IllegalArgumentException("Invalid OpusHead stream count: 0");
            }
            // Coupled stream count cannot exceed total stream count.
            if (coupledStreamCount > streamCount) {
                throw new IllegalArgumentException(
                        "Invalid OpusHead coupled stream count " + coupledStreamCount
                                + " > stream count " + streamCount);
            }
            // Total decoded channels (N + M) must fit in an unsigned byte (<= 255).
            if (streamCount + coupledStreamCount > 255) {
                throw new IllegalArgumentException(
                        "Invalid OpusHead total decoded channels (streamCount + coupledStreamCount > 255)");
            }

            // Read the channel mapping table bytes.
            channelMapping = new byte[channelCount];
            buf.get(channelMapping);
            // Each mapping entry must be < (N + M), or 255 to indicate a silent output channel.
            int maxIndex = streamCount + coupledStreamCount;
            for (byte rawIndex : channelMapping) {
                int index = rawIndex & 0xFF;
                if (index >= maxIndex && index != 255) {
                    throw new IllegalArgumentException(
                            "Invalid OpusHead channel mapping index: " + index + " (max " + (maxIndex - 1) + " or 255)");
                }
            }
        }

        // Return the validated immutable OpusHead record.
        return new OpusHead(
                version,
                channelCount,
                preSkip,
                inputSampleRate,
                outputGain,
                channelMappingFamily,
                streamCount,
                coupledStreamCount,
                channelMapping);
    }

    /**
     * Parses an Opus comment header ({@code OpusTags}) per RFC 7845 §5.2.
     */
    public static OpusTags parseOpusTags(byte[] data) {
        // OpusTags must be at least 16 bytes (8 magic + 4 vendor length + 4 comment count) and match magic.
        if (data.length < 16 || !startsWith(data, OPUS_TAGS_MAGIC)) {
            throw new IllegalArgumentException("Invalid OpusTags header: missing magic or shorter than 16 bytes");
        }

        // Wrap bytes in a little-endian buffer.
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        // Skip the 8-byte "OpusTags" signature.
        buf.position(8);

        // Read unsigned 32-bit length of the UTF-8 vendor string.
        long vendorLength = buf.getInt() & 0xFFFFFFFFL;
        // Verify the packet actually contains that many remaining bytes.
        if (vendorLength > buf.remaining()) {
            throw new IllegalArgumentException("Truncated OpusTags vendor string");
        }
        // Extract and decode the UTF-8 vendor string.
        byte[] vendorBytes = new byte[(int) vendorLength];
        buf.get(vendorBytes);
        String vendor = new String(vendorBytes, StandardCharsets.UTF_8);

        // Ensure there are 4 bytes left for the user comment list count.
        if (buf.remaining() < 4) {
            throw new IllegalArgumentException("Truncated OpusTags user comment list length");
        }
        // Read unsigned 32-bit number of user comment entries.
        long commentCount = buf.getInt() & 0xFFFFFFFFL;
        // Cap initial ArrayList capacity to avoid huge pre-allocations on malformed counts.
        List<String> comments = new ArrayList<>((int) Math.min(commentCount, 64));

        // Read each length-prefixed UTF-8 user comment string.
        for (long i = 0; i < commentCount; i++) {
            // Ensure the 4-byte comment length field is present.
            if (buf.remaining() < 4) {
                throw new IllegalArgumentException("Truncated OpusTags comment length at index " + i);
            }
            // Read unsigned 32-bit comment string length.
            long commentLength = buf.getInt() & 0xFFFFFFFFL;
            // Verify the comment string bytes fit inside the remaining packet data.
            if (commentLength > buf.remaining()) {
                throw new IllegalArgumentException("Truncated OpusTags comment string at index " + i);
            }
            // Extract and decode the UTF-8 comment string.
            byte[] commentBytes = new byte[(int) commentLength];
            buf.get(commentBytes);
            comments.add(new String(commentBytes, StandardCharsets.UTF_8));
        }

        // Ignore any trailing padding bytes allowed by RFC 7845 §5.2 and return an immutable copy.
        return new OpusTags(vendor, List.copyOf(comments));
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        // A shorter array cannot start with the given prefix.
        if (data.length < prefix.length) {
            return false;
        }
        // Compare each prefix byte against the corresponding byte in data.
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void close() throws IOException {
        // Close the underlying OggParser (and its InputStream).
        oggParser.close();
    }

    // Per-logical-bitstream Opus header state.
    private static final class OpusStreamState {
        // Header progress counter: 0 = expecting OpusHead, 1 = expecting OpusTags, 2 = audio.
        int headerCount;
        // True once a packet with segmentEnded=true has been processed for this stream.
        boolean segmentEnded;
        // Parsed OpusHead identification header.
        OpusHead head;
        // Parsed OpusTags comment header.
        OpusTags tags;
    }
}

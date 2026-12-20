package me.rainma22.Raymond.dataprovider;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.rainma22.Raymond.Debug.Debugger;
import me.rainma22.Raymond.Utils.HashUtils;
import me.rainma22.Raymond.ogg.OggPacket;
import me.rainma22.Raymond.ogg.OggPage;

/**
 * Pull-based Ogg container parser compliant with RFC 3533.
 *
 * <p>Handles only Ogg page framing, CRC-32 validation, resynchronization, and lacing
 * packet reassembly. Codec-specific packet parsing (such as Opus) belongs in a higher
 * layer like {@link OpusPacketParser}.
 */
public class OggParser implements AutoCloseable {

    // 4-byte capture pattern that starts every Ogg page (RFC 3533).
    private static final byte[] OGG_CAPTURE_PATTERN = {'O', 'g', 'g', 'S'};
    // Only Ogg encapsulation version 0 is defined by RFC 3533.
    private static final int OGG_VERSION = 0;
    // Fixed portion of an Ogg page header before the variable-length segment table.
    private static final int OGG_HEADER_FIXED_SIZE = 27;

    // Header type flag: first packet on this page continues from the previous page.
    public static final int FLAG_CONTINUED = 0x01;
    // Header type flag: beginning of a logical bitstream (first page).
    public static final int FLAG_BOS = 0x02;
    // Header type flag: end of a logical bitstream (segmentEnded).
    public static final int FLAG_SEGMENT_ENDED = 0x04;

    // Buffered wrapper so byte-by-byte capture pattern scanning stays fast.
    private final BufferedInputStream in;
    // Per-logical-bitstream packet reassembly state indexed by stream serial number.
    private final Map<Integer, LogicalStream> streams = new HashMap<>();
    // Queue of fully assembled Ogg packets waiting to be returned to the caller.
    private final Deque<OggPacket> readyPackets = new ArrayDeque<>();
    // Tracks whether the underlying InputStream has reached EOF.
    private boolean eof;

    public OggParser(InputStream inputStream) {
        // Reject null streams immediately to avoid later NullPointerExceptions.
        if (inputStream == null) {
            throw new IllegalArgumentException("inputStream must not be null");
        }
        // Reuse the input stream directly if it is already buffered; otherwise wrap it.
        this.in = (inputStream instanceof BufferedInputStream bis)
                ? bis
                : new BufferedInputStream(inputStream);
    }

    public boolean isEndOfFile() {
        // Only report EOF once both the input stream and the queued packets are exhausted.
        return eof && readyPackets.isEmpty();
    }

    /**
     * Returns the next complete Ogg packet from any logical bitstream in the container,
     * or {@code null} at EOF.
     */
    public OggPacket readPacket() throws IOException {
        // Keep reading and processing pages until at least one complete packet is queued or EOF hits.
        while (readyPackets.isEmpty() && !eof) {
            // Read and CRC-verify the next valid Ogg page.
            OggPage page = readPage();
            // Null indicates no more valid pages exist in the input stream.
            if (page == null) {
                // Mark EOF so future calls exit immediately.
                eof = true;
                // Stop looping since there are no more pages to process.
                break;
            }
            // Split the page body into laced packets and enqueue any completed ones.
            processPage(page);
        }
        // Remove and return the oldest ready packet, or null if the queue is empty.
        return readyPackets.pollFirst();
    }

    /**
     * Reads, parses, and CRC-verifies the next Ogg page (RFC 3533).
     * Re-synchronizes byte-by-byte on {@code "OggS"} if needed and skips pages with invalid CRCs.
     *
     * @return the next valid {@link OggPage}, or {@code null} if EOF is reached.
     */
    public OggPage readPage() throws IOException {
        // Loop so invalid-version or CRC-failed pages are skipped automatically.
        while (true) {
            // Advance byte-by-byte until the 4-byte "OggS" capture pattern is matched.
            if (!syncToCapturePattern()) {
                // Hit EOF before finding another page header.
                eof = true;
                return null;
            }

            // Allocate a buffer for the fixed 27-byte Ogg page header.
            byte[] header = new byte[OGG_HEADER_FIXED_SIZE];
            // Copy the already-consumed "OggS" bytes into the start of the header buffer.
            System.arraycopy(OGG_CAPTURE_PATTERN, 0, header, 0, 4);
            // Read the remaining 23 header bytes from the input stream.
            if (!readFully(header, 4, OGG_HEADER_FIXED_SIZE - 4)) {
                // Truncated page header means we reached EOF.
                eof = true;
                return null;
            }

            // Wrap the header in a little-endian ByteBuffer per RFC 3533.
            ByteBuffer headerBuf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
            // Skip past the 4-byte "OggS" capture pattern.
            headerBuf.position(4);
            // Read unsigned stream structure version (must be 0).
            int version = headerBuf.get() & 0xFF;
            // Read unsigned header type bitfield (continued / BOS / segmentEnded).
            int headerType = headerBuf.get() & 0xFF;
            // Read 64-bit granule position (-1 means no packet ends on this page).
            long granulePosition = headerBuf.getLong();
            // Read 32-bit logical bitstream serial number.
            int streamSerial = headerBuf.getInt();
            // Read 32-bit page sequence number as signed int first.
            int pageSequenceNumberInt = headerBuf.getInt();
            // Widen the 32-bit sequence number to an unsigned value in a long.
            long pageSequenceNumber = pageSequenceNumberInt & 0xFFFFFFFFL;
            // Read the 32-bit CRC checksum stored in the page header.
            int storedCrc = headerBuf.getInt();
            // Read unsigned count of lacing entries in the segment table (0..255).
            int segmentCount = headerBuf.get() & 0xFF;

            // Reject pages with an unsupported Ogg format version and resync to the next "OggS".
            if (version != OGG_VERSION) {
                Debugger.getInstance().log(
                        "Unsupported Ogg version " + version + ", resyncing",
                        Debugger.WARNING);
                continue;
            }

            // Allocate and read the variable-length segment table (one byte per segment).
            byte[] segmentTable = new byte[segmentCount];
            if (!readFully(segmentTable, 0, segmentCount)) {
                // Truncated segment table means we reached EOF.
                eof = true;
                return null;
            }

            // Sum all unsigned lacing values to determine the exact byte size of the page body.
            int bodyLength = 0;
            for (byte lacing : segmentTable) {
                bodyLength += lacing & 0xFF;
            }

            // Allocate and read the full page body payload.
            byte[] body = new byte[bodyLength];
            if (!readFully(body, 0, bodyLength)) {
                // Truncated page body means we reached EOF.
                eof = true;
                return null;
            }

            // Compute the RFC 3533 CRC-32 over header (checksum bytes zeroed), segment table, and body.
            int computedCrc = HashUtils.oggCrc32(header, segmentTable, body);
            // Discard corrupt pages and resync to the next "OggS" marker.
            if (computedCrc != storedCrc) {
                Debugger.getInstance().log(
                        String.format(
                                "Ogg page CRC mismatch (stream=%d seq=%d expected=0x%08x actual=0x%08x), skipping",
                                streamSerial, pageSequenceNumber, storedCrc, computedCrc),
                        Debugger.WARNING);
                continue;
            }

            // Return the validated Ogg page.
            return new OggPage(
                    version,
                    headerType,
                    granulePosition,
                    streamSerial,
                    pageSequenceNumber,
                    storedCrc,
                    segmentTable,
                    body);
        }
    }

    private void processPage(OggPage page) {
        // Check whether this page starts a new logical bitstream.
        boolean isBos = (page.headerType() & FLAG_BOS) != 0;
        // Check whether this page marks the end of the logical bitstream (segmentEnded).
        boolean isSegmentEnded = (page.headerType() & FLAG_SEGMENT_ENDED) != 0;
        // Check whether the first segment continues an unfinished packet from the prior page.
        boolean isContinued = (page.headerType() & FLAG_CONTINUED) != 0;

        // Track the logical stream state; reset it when a BOS page starts a new stream.
        LogicalStream stream;
        if (isBos) {
            // Create a fresh logical stream object for the new stream serial.
            stream = new LogicalStream(page.streamSerial());
            // Store (or replace, for chained streams reusing a serial) the stream entry.
            streams.put(page.streamSerial(), stream);
        } else {
            // Fetch the existing stream, or create one if we joined mid-stream.
            stream = streams.computeIfAbsent(page.streamSerial(), LogicalStream::new);
        }

        // Detect missing/dropped pages by checking if the sequence number skipped ahead.
        if (!isBos && stream.lastPageSequence != -1 && stream.lastPageSequence + 1 != page.pageSequenceNumber()) {
            Debugger.getInstance().log(
                    "Ogg page sequence gap in stream " + page.streamSerial()
                            + ": expected " + (stream.lastPageSequence + 1)
                            + " but got " + page.pageSequenceNumber()
                            + "; discarding incomplete packet",
                    Debugger.WARNING);
            // Drop any partial packet bytes because intervening data was lost.
            stream.resetCurrentPacket();
        }
        // Record the latest page sequence number seen for this logical stream.
        stream.lastPageSequence = page.pageSequenceNumber();

        // If the page is NOT marked continued but we still had unfinished bytes, discard them.
        if (!isContinued && stream.hasPendingPacketData()) {
            Debugger.getInstance().log(
                    "Uncontinued Ogg page arrived with incomplete packet in stream " + page.streamSerial()
                            + "; discarding incomplete packet",
                    Debugger.WARNING);
            stream.resetCurrentPacket();
        }

        // If the page IS marked continued but we have no prior bytes, skip the leading partial packet.
        boolean discardContinued = isContinued && !stream.hasPendingPacketData();
        if (discardContinued) {
            Debugger.getInstance().log(
                    "Continued Ogg page arrived with no pending packet in stream " + page.streamSerial()
                            + "; discarding leading continued segment",
                    Debugger.WARNING);
        }

        // Grab the lacing table and raw body bytes for slicing into packets.
        byte[] segmentTable = page.segmentTable();
        byte[] body = page.body();
        // Current read cursor inside the page body array.
        int bodyOffset = 0;

        // Holds every packet that completes on this page.
        List<byte[]> completedOnPage = new ArrayList<>();
        // Walk each lacing value to assemble packets according to RFC 3533 rules.
        for (byte rawLacing : segmentTable) {
            // Interpret the lacing byte as an unsigned segment length (0..255).
            int lacing = rawLacing & 0xFF;
            // Append segment bytes unless we are discarding a stray continued packet.
            if (!discardContinued && lacing > 0) {
                stream.currentPacket.write(body, bodyOffset, lacing);
            }
            // Advance past this segment inside the page body.
            bodyOffset += lacing;

            // Any lacing value strictly less than 255 terminates the current packet.
            if (lacing < 255) {
                if (discardContinued) {
                    // We reached the end of the discarded partial packet; resume normal assembly.
                    discardContinued = false;
                } else {
                    // Finalize the assembled packet and reset the accumulator for the next packet.
                    completedOnPage.add(stream.takeCurrentPacket());
                }
            }
        }

        // True when this page holds exactly one completed packet and no trailing partial packet.
        boolean singlePacketOnPage = (completedOnPage.size() == 1) && !stream.hasPendingPacketData();

        // Enqueue each completed packet along with its framing metadata.
        for (int i = 0; i < completedOnPage.size(); i++) {
            // Raw bytes of the completed packet.
            byte[] packetData = completedOnPage.get(i);
            // Only the final completed packet gets the page's granule position and segmentEnded flag
            // (and only if no trailing packet continues onto the next page).
            boolean isLastPacketOnPage = (i == completedOnPage.size() - 1) && !stream.hasPendingPacketData();
            // Assign granule position to the last completed packet; others get -1 per RFC 3533.
            long packetGranule = isLastPacketOnPage ? page.granulePosition() : -1L;
            // Mark segmentEnded only on the last packet of the final page.
            boolean packetSegmentEnded = isSegmentEnded && isLastPacketOnPage;

            // Enqueue the assembled Ogg packet for codec parsers or callers.
            readyPackets.addLast(new OggPacket(
                    page.streamSerial(),
                    packetGranule,
                    page.pageSequenceNumber(),
                    isBos,
                    singlePacketOnPage,
                    packetSegmentEnded,
                    packetData));
        }

        // Record that this logical bitstream segment has ended.
        if (isSegmentEnded) {
            stream.segmentEnded = true;
        }
    }

    private boolean syncToCapturePattern() throws IOException {
        // Count how many consecutive bytes of "OggS" have matched so far.
        int matched = 0;
        // Scan byte-by-byte until all 4 bytes of "OggS" are matched consecutively.
        while (matched < OGG_CAPTURE_PATTERN.length) {
            // Read one byte from the buffered stream (-1 means EOF).
            int next = in.read();
            if (next == -1) {
                return false;
            }
            // If this byte matches the next expected magic byte, advance the match count.
            if ((byte) next == OGG_CAPTURE_PATTERN[matched]) {
                matched++;
            } else {
                // Otherwise restart from 1 if this byte itself is 'O', else reset to 0.
                matched = ((byte) next == OGG_CAPTURE_PATTERN[0]) ? 1 : 0;
            }
        }
        return true;
    }

    private boolean readFully(byte[] dst, int offset, int length) throws IOException {
        // Track how many bytes have been copied into dst so far.
        int totalRead = 0;
        // Loop because InputStream.read() may return fewer bytes than requested in one call.
        while (totalRead < length) {
            // Read remaining bytes starting right after what was already read.
            int read = in.read(dst, offset + totalRead, length - totalRead);
            // Return false immediately if EOF is hit before length bytes are read.
            if (read == -1) {
                return false;
            }
            // Accumulate the byte count read in this iteration.
            totalRead += read;
        }
        return true;
    }

    @Override
    public void close() throws IOException {
        // Close the underlying buffered input stream.
        in.close();
    }

    // Per-logical-bitstream state for reassembling packets across pages.
    private static final class LogicalStream {
        // Logical bitstream serial number.
        final int serial;
        // Sequence number of the most recently processed page (-1 before any page).
        long lastPageSequence = -1;
        // True once a page with FLAG_SEGMENT_ENDED has been processed for this stream.
        boolean segmentEnded;
        // Accumulates segments of a packet that spans multiple segments or pages.
        final ByteArrayOutputStream currentPacket = new ByteArrayOutputStream();

        LogicalStream(int serial) {
            this.serial = serial;
        }

        boolean hasPendingPacketData() {
            // True if a packet started earlier and has not yet been terminated by lacing < 255.
            return currentPacket.size() > 0;
        }

        byte[] takeCurrentPacket() {
            // Snapshot the accumulated packet bytes.
            byte[] bytes = currentPacket.toByteArray();
            // Clear the buffer so it can accumulate the next packet.
            currentPacket.reset();
            return bytes;
        }

        void resetCurrentPacket() {
            // Discard any incomplete packet bytes (e.g. after a page gap).
            currentPacket.reset();
        }
    }
}

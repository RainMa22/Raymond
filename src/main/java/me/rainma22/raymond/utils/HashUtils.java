package me.rainma22.raymond.utils;

import java.util.Arrays;
import java.util.zip.CRC32;

/**
 * Utility methods for computing CRC-32 checksums.
 */
public final class HashUtils {

    // RFC 3533 Ogg CRC-32 polynomial (direct / non-reflected).
    private static final int OGG_CRC_POLYNOMIAL = 0x04C11DB7;
    // Offset and length of the 4-byte checksum field inside an Ogg page header.
    private static final int OGG_CHECKSUM_OFFSET = 22;
    private static final int OGG_CHECKSUM_LENGTH = 4;

    // Precomputed lookup table for RFC 3533 Ogg CRC-32 calculation.
    private static final int[] OGG_CRC_TABLE = buildOggCrcTable();

    private HashUtils() {
    }

    /**
     * Computes a standard IEEE 802.3 CRC-32 checksum using the built-in {@link CRC32}.
     *
     * <p>Note: do not use this for Ogg pages — RFC 3533 requires a non-reflected CRC-32
     * with initial value 0 and no final XOR; use {@link #oggCrc32(byte[], byte[], byte[])} instead.
     */
    public static int crc32(byte[]... parts) {
        // Delegate standard CRC-32 computation to the JDK built-in implementation.
        CRC32 crc = new CRC32();
        for (byte[] part : parts) {
            crc.update(part);
        }
        return (int) crc.getValue();
    }

    /**
     * Computes the RFC 3533 Ogg page CRC-32 checksum (polynomial {@code 0x04C11DB7},
     * non-reflected, initial value {@code 0}, no final XOR) with header bytes 22..25 zeroed.
     *
     * <p>The JDK's {@link CRC32} cannot be used here because it implements the reflected
     * IEEE 802.3 variant (init {@code 0xFFFFFFFF}, final XOR {@code 0xFFFFFFFF}).
     */
    public static int oggCrc32(byte[] header, byte[] segmentTable, byte[] body) {
        // Copy the header and zero the 4-byte checksum field using Arrays utilities.
        byte[] headerWithZeroChecksum = Arrays.copyOf(header, header.length);
        Arrays.fill(headerWithZeroChecksum, OGG_CHECKSUM_OFFSET, OGG_CHECKSUM_OFFSET + OGG_CHECKSUM_LENGTH, (byte) 0);

        // Ogg CRC starts at 0.
        int crc = 0;
        // Update CRC over the header, segment table, and page body in order.
        crc = updateOggCrc(crc, headerWithZeroChecksum);
        crc = updateOggCrc(crc, segmentTable);
        crc = updateOggCrc(crc, body);
        // Ogg CRC uses no final XOR.
        return crc;
    }

    private static int updateOggCrc(int crc, byte[] data) {
        // Process each byte using the precomputed non-reflected CRC lookup table.
        for (byte raw : data) {
            int unsignedByte = Byte.toUnsignedInt(raw);
            crc = (crc << 8) ^ OGG_CRC_TABLE[((crc >>> 24) ^ unsignedByte) & 0xFF];
        }
        return crc;
    }

    private static int[] buildOggCrcTable() {
        // Allocate the 256-entry byte lookup table.
        int[] table = new int[256];
        // Precompute the CRC remainder for each possible byte value (0..255).
        for (int i = 0; i < 256; i++) {
            // Place the byte in the top 8 bits of the 32-bit register.
            int r = i << 24;
            // Perform 8 rounds of polynomial division with 0x04C11DB7.
            for (int j = 0; j < 8; j++) {
                if ((r & 0x80000000) != 0) {
                    r = (r << 1) ^ OGG_CRC_POLYNOMIAL;
                } else {
                    r <<= 1;
                }
            }
            table[i] = r;
        }
        return table;
    }
}

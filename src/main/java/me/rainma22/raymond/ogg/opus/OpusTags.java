package me.rainma22.raymond.ogg.opus;

import java.util.List;

// Immutable representation of a parsed OpusTags packet (RFC 7845 §5.2).
public record OpusTags(String vendor, List<String> comments) {
}

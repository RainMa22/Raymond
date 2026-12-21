package me.rainma22.Raymond.dataop.model;

public record ContentModel(
        long id,
        long messageId,
        String mimeType,
        byte[] data) {
}

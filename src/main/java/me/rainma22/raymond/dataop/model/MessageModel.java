package me.rainma22.raymond.dataop.model;

import dev.langchain4j.data.message.ChatMessage;

public record MessageModel(long id, ChatMessage chatMessage) {
    
}

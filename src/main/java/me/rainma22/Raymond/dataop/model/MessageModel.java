package me.rainma22.Raymond.dataop.model;

import dev.langchain4j.data.message.ChatMessage;

public record MessageModel(long id, ChatMessage chatMessage) {
    
}

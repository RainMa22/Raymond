package me.rainma22.Raymond.llm;

import dev.langchain4j.data.message.ChatMessage;

public interface Chattable {
    public String chat(String newMessageString);
    public String chat(ChatMessage newMessage);
}

package me.rainma22.Raymond.llm;

import java.util.ArrayList;
import java.util.List;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;

public class ChatBot {
    List<ChatMessage> history = new ArrayList<>();
    private static final ChatModel MODEL = OpenAiChatModel.builder()
            .apiKey("a")
            .baseUrl("http://localhost:9931")
            .modelName("any")
            .reasoningEffort("none") // tools with this model need it, see Get Started
            .build();

    public ChatBot(String systemMsgString) {
        this(SystemMessage.from(systemMsgString));
    }

    public ChatBot(SystemMessage systemMessage) {
        this(systemMessage, null);
    }

    public ChatBot(SystemMessage systemMessage, List<ChatMessage> history) {
        if (systemMessage != null) {
            this.history.add(systemMessage);
        }
        if (history != null) {
            this.history.addAll(history);
        }
    }

    public String chat(String newMessageString){
        return chat(UserMessage.from(newMessageString));
    }
    public String chat(ChatMessage newMessage) {
        history.add(newMessage);
        AiMessage response = MODEL.chat(history).aiMessage();
        history.add(response);

        // TODO: choose to compact if close to context limit
        return response.text();
    }

}

package me.rainma22.Raymond.llm;

import java.util.ArrayList;
import java.util.List;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import me.rainma22.Raymond.GlobalOptions;
import me.rainma22.Raymond.llm.memory.BotMemory;

public class MemoryChatBot implements Chattable {
    private BotMemory memory;
    private GlobalOptions globalOptions = GlobalOptions.getGlobalOptions();
    private final ChatModel MODEL = new ModelSelector().getModel(
            globalOptions.getLLMMode(),
            globalOptions.getLLMBaseUrl(),
            globalOptions.getLLMAPIKey(),
            globalOptions.getLLMModel()).orElse(null);

    private boolean enabled = (MODEL != null);

    public MemoryChatBot() {
        this(new BotMemory());
    }

    public MemoryChatBot(BotMemory memory) {
        this.memory = memory;
    }

    public String chat(String newMessageString) {
        return chat(UserMessage.from(newMessageString));
    }

    public String chat(ChatMessage newMessage) {
        if (!enabled) {
            return "Sorry, but LLM Chat is not enabled in this setup.";
        }
        try {
            memory.addMessage(newMessage);
            
            AiMessage response = MODEL.chat(memory.renderAsChatMessages()).aiMessage();
            memory.addMessage(response);

            // TODO: choose to compact if close to context limit
            return response.text();
        } catch (Exception e) {
            e.printStackTrace();
            return String.join("\n", e.toString(), e.getMessage());
        }

    }

}

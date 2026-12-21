package me.rainma22.Raymond.llm;

import java.util.ArrayList;
import java.util.List;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import me.rainma22.Raymond.GlobalOptions;

public class ChatBot {
    List<ChatMessage> history = new ArrayList<>();
    private GlobalOptions globalOptions = GlobalOptions.getGlobalOptions();
    private final ChatModel MODEL = GoogleAiGeminiChatModel.builder()
                        .apiKey(globalOptions.getLLMAPIKey())
                        .baseUrl(globalOptions.getLLMBaseUrl())
                        .modelName(globalOptions.getLLMModel())
                        .build();
    private boolean enabled = (MODEL != null);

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

    public String chat(String newMessageString) {
        return chat(UserMessage.from(newMessageString));
    }

    public String chat(ChatMessage newMessage) {
        if (!enabled) {
            return "Sorry, but LLM Chat is not enabled in this setup.";
        }
        try {

            history.add(newMessage);
            AiMessage response = MODEL.chat(history).aiMessage();
            history.add(response);

            // TODO: choose to compact if close to context limit
            return response.text();
        } catch (Exception e) {
            e.printStackTrace();
            return String.join("\n",e.toString(), e.getMessage());
        }

    }

}

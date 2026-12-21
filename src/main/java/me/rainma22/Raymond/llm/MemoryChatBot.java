package me.rainma22.Raymond.llm;

import org.json.JSONObject;

import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import me.rainma22.Raymond.GlobalOptions;
import me.rainma22.Raymond.llm.memory.BotMemory;
import me.rainma22.Raymond.llm.tools.DecriptionTools;

public class MemoryChatBot implements Chattable {
    private BotMemory memory;
    private GlobalOptions globalOptions = GlobalOptions.getGlobalOptions();
    private final ChatModel MODEL = new ModelSelector().getModel(
            globalOptions.getLLMMode(),
            globalOptions.getLLMBaseUrl(),
            globalOptions.getLLMAPIKey(),
            globalOptions.getLLMModel()).orElse(null);

    private boolean enabled = (MODEL != null);
    private DecriptionTools personalityTools;

    public MemoryChatBot() {
        this(new BotMemory());
    }

    public MemoryChatBot(BotMemory memory) {
        this.memory = memory;
        personalityTools = DecriptionTools.from(memory);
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
            ChatRequest req = ChatRequest.builder()
                .messages(memory.renderAsChatMessages())
                .toolSpecifications(ToolSpecifications.toolSpecificationsFrom(personalityTools))
                .build();
            AiMessage response;
            do{
                response = MODEL.chat(req).aiMessage();
                memory.addMessage(response);
                if(response.hasToolExecutionRequests()){
                    var reqs = response.toolExecutionRequests();
                    reqs.stream()
                    .map(req -> {
                        req.name();
                        req.arguments();
                        return null;
                    })
                }
                System.out.println(response.toString());
                // TODO: choose to compact if close to context limit
            } while(true);
                return response.text();
        } catch (Exception e) {
            e.printStackTrace();
            return String.join("\n", e.toString(), e.getMessage());
        }

    }

}

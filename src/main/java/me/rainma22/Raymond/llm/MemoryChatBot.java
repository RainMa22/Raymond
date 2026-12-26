package me.rainma22.Raymond.llm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import me.rainma22.Raymond.llm.memory.AbstractBotMemory;
import me.rainma22.Raymond.llm.memory.DBBotMemory;
import me.rainma22.Raymond.llm.tools.DiscordTools;
import me.rainma22.Raymond.llm.tools.MemoryTools;
import me.rainma22.Raymond.llm.tools.MusicTools;
import me.rainma22.Raymond.options.GlobalOptions;
import net.dv8tion.jda.api.entities.Guild;

import static me.rainma22.Raymond.llm.helpers.ContentFunction.wrap;

public class MemoryChatBot implements MusicToolsChattable {
    private AbstractBotMemory memory;
    private GlobalOptions globalOptions = GlobalOptions.getGlobalOptions();
    private final ChatModel MODEL = new ModelSelector().getModel(globalOptions.getLLM()).orElse(null);

    private boolean enabled = (MODEL != null);
    private MemoryTools personalityTools;
    private MusicTools musicTools = null;
    private DiscordTools discordTools = null;

    public MusicTools getMusicTools() {
        return musicTools;
    }

    public DiscordTools getDiscordTools() {
        return discordTools;
    }

    public void refreshToolSpecs() {
        toolSpecs.clear();
        if (personalityTools != null) {
            toolSpecs.addAll(ToolSpecifications.toolSpecificationsFrom(personalityTools));
        }
        if (musicTools != null) {
            toolSpecs.addAll(ToolSpecifications.toolSpecificationsFrom(musicTools));
        }
        if (discordTools != null) {
            toolSpecs.addAll(ToolSpecifications.toolSpecificationsFrom(discordTools));
        }
    }

    public void setDiscordTools(DiscordTools discordTools) {
        this.discordTools = discordTools;
        if (discordTools == null) {
            toolMap.remove("getEffectiveName");
        } else {
            toolMap.put("getEffectiveName", wrap(discordTools::getEffectiveNameJson));
        }
        refreshToolSpecs();
    }

    public void setMusicTools(MusicTools musicTools) {
        this.musicTools = musicTools;
        if (musicTools == null) {
            toolMap.remove("QueueMusic");
            toolMap.remove("SkipMusic");
            toolMap.remove("Seek");
            toolMap.remove("StopMusic");
            toolMap.remove("ViewQueue");
            toolMap.remove("SearchMusic");
            toolMap.remove("GetVolumeTool");
            toolMap.remove("SetVolumeTool");
        } else {
            toolMap.put("QueueMusic", wrap(musicTools::QueueMusicJson));
            toolMap.put("SkipMusic", wrap(musicTools::SkipMusicJson));
            toolMap.put("Seek", wrap(musicTools::SeekJson));
            toolMap.put("StopMusic", wrap(musicTools::StopMusicJson));
            toolMap.put("ViewQueue", wrap(musicTools::ViewQueueJson));
            toolMap.put("SearchMusic", wrap(musicTools::SearchMusicJson));
            toolMap.put("GetVolumeTool", wrap(musicTools::GetVolumeToolJson));
            toolMap.put("SetVolumeTool", wrap(musicTools::SetVolumeToolJson));
        }
        refreshToolSpecs();
    }

    private List<ToolSpecification> toolSpecs = new ArrayList<>();
    private Map<String, Function<String, List<Content>>> toolMap = new HashMap<>();

    public MemoryChatBot(Guild guild) {
        this(new DBBotMemory(guild), guild);
    }

    public MemoryChatBot(AbstractBotMemory memory) {
        this(memory, null);
    }

    public MemoryChatBot(AbstractBotMemory memory, Guild guild) {
        this.memory = memory;
        personalityTools = MemoryTools.from(memory, guild);
        this.refreshToolSpecs();
        toolMap.put("updateMemory", wrap(personalityTools::updateMemoryJson));
        toolMap.put("addMemory", wrap(personalityTools::addMemoryJson));
    }

    public String chat(String newMessageString) {
        return chat(UserMessage.from(newMessageString));
    }

    public String chat(ChatMessage newMessage) {
        if (!enabled) {
            return "Sorry, but LLM Chat is not enabled in this setup.";
        }
        try {
            AiMessage response = AiMessage.from("Unknown Error, no response from LLM.");
            memory.addMessage(newMessage);
            do {
                ChatRequest req = ChatRequest.builder()
                        .messages(memory.renderAsChatMessages())
                        .toolSpecifications(toolSpecs)
                        .build();
                response = MODEL.chat(req).aiMessage();
                memory.addMessage(response);
                if (response.hasToolExecutionRequests()) {
                    var reqs = response.toolExecutionRequests();
                    for (var toolReq : reqs) {
                        memory.addMessage(ToolExecutionResultMessage.builder()
                                .id(toolReq.id())
                                .toolName(toolReq.name())
                                .contents(toolMap.get(toolReq.name()).apply(toolReq.arguments()))
                                .build());
                    }
                }
            } while (response.hasToolExecutionRequests());
            return response.text();
        } catch (Exception e) {
            e.printStackTrace();
            return String.join("\n", e.toString(), e.getMessage());
        }

    }

}

package me.rainma22.Raymond.llm.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import me.rainma22.Raymond.dataop.controller.BotMemoryController;
import net.dv8tion.jda.api.entities.Guild;

/**
 * Custom Memory for designed for the Raymond Music Bot LLM extension
 * stores:
 * - the personalities of each user
 * - the most recent N messages (short term memory)
 * - the tools allowed for the bot to use
 */
// TODO: support of Guild roles, etc.
public class DBBotMemory extends AbstractBotMemory {
    private Guild guild;
    private int nMessages = 32;
    private final BotMemoryController controller;

    public DBBotMemory(Guild guild) {
        this(guild, 32);
    }

    public DBBotMemory(Guild guild, int nMessages) {
        this.guild = guild;
        this.nMessages = nMessages;
        controller = new BotMemoryController();
    }

    @Override
    public List<ChatMessage> renderAsChatMessages() {
        List<ChatMessage> res = new ArrayList<>();
        String systemString = String.join("\n\n", SYSTEM_PROMPT,
                renderMemories());
        res.add(SystemMessage.from(systemString));
        res.addAll(controller.getMessages(guild.getIdLong(), nMessages));
        return res;
    }

    @Override
    public void addMessage(ChatMessage msg) {
        controller.addMessage(guild.getIdLong(), msg);
    }

    @Override
    public Map<String, String> getMemories() {
        return controller.getMemories(guild.getIdLong());
    }

    @Override
    public void setMemories(Map<String, String> userMemories) {
        controller.saveMemories(guild.getIdLong(), userMemories);
    }

}

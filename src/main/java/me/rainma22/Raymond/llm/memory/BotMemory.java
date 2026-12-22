package me.rainma22.Raymond.llm.memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import me.rainma22.Raymond.dataop.model.MessageModel;
import me.rainma22.Raymond.llm.helpers.DroppingDeque;

/**
 * Custom Memory for designed for the Raymond Music Bot LLM extension
 * stores:
 * - the personalities of each user
 * - the most recent N messages (short term memory)
 * - the tools allowed for the bot to use
 */
// TODO: support of Guild roles, etc.
public class BotMemory extends AbstractBotMemory {

    private Map<String, String> memories = new HashMap<>();
    private Deque<ChatMessage> pastNMessages;

    public BotMemory() {
        this(32);
    }

    public BotMemory(int nMessages) {
        this(Map.of(), nMessages);
    }

    public BotMemory(Map<String, String> memories, int nMessages) {
        this.memories.putAll(memories);
        pastNMessages = new DroppingDeque<>(nMessages);
    }

    @Override
    public List<ChatMessage> renderAsChatMessages() {
        List<ChatMessage> res = new ArrayList<>();
        String systemString = String.join("\n\n", SYSTEM_PROMPT,
                renderMemories());
        res.add(SystemMessage.from(systemString));
        res.addAll(pastNMessages);

        return res;

    }

    @Override
    public void addMessage(ChatMessage msg) {
        pastNMessages.addLast(msg);
    }

    @Override
    public Map<String, String> getMemories() {
        return memories;
    }

    @Override
    public void setMemories(Map<String, String> userPersonalities) {
        this.memories = userPersonalities;
    }

}

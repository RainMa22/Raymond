package me.rainma22.raymond.llm.memory;

import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import dev.langchain4j.data.message.ChatMessage;
import me.rainma22.raymond.options.PersonaOptions;

/**
 * Base class for bot memory implementations storing per-user memories and
 * recent chat messages.
 */
public abstract class AbstractBotMemory {
    private static final PersonaOptions personaOptions = PersonaOptions.getPersonaOptions();
    protected static final String SYSTEM_PROMPT = personaOptions.getSystemPrompt();

    protected String renderMemories() {
        StringJoiner joiner = new StringJoiner("\n");
        String header = "Below are the memories for each of the members in chat: ";
        joiner.add(header);
        Map<String, String> memories = getMemories();
        if (memories != null) {
            memories.entrySet().stream()
                    .map(e -> String.join(":", e.getKey(), e.getValue()))
                    .forEach(joiner::add);
        }
        return joiner.toString();
    }

    public abstract List<ChatMessage> renderAsChatMessages();

    public abstract void addMessage(ChatMessage msg);

    public abstract Map<String, String> getMemories();

    public abstract void setMemories(Map<String, String> userPersonalities);
}

package me.rainma22.raymond.llm.tools;

import dev.langchain4j.data.message.ChatMessage;
import me.rainma22.raymond.llm.memory.AbstractBotMemory;
import me.rainma22.raymond.llm.tools.MemoryTools;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryToolsTest {

    private static class InMemoryBotMemory extends AbstractBotMemory {
        private Map<String, String> memories = new HashMap<>();

        @Override
        public List<ChatMessage> renderAsChatMessages() {
            return List.of();
        }

        @Override
        public void addMessage(ChatMessage msg) {
        }

        @Override
        public Map<String, String> getMemories() {
            return new HashMap<>(memories);
        }

        @Override
        public void setMemories(Map<String, String> userPersonalities) {
            memories = new HashMap<>(userPersonalities);
        }
    }

    @Test
    void updateAndAddMemoryNormalizeValidGuildMemberId() {
        InMemoryBotMemory memory = new InMemoryBotMemory();
        Set<String> guildMembers = Set.of("123456789012345678");
        MemoryTools tools = MemoryTools.from(memory, guildMembers::contains);

        tools.updateMemory("<@123456789012345678>", "likes jazz");
        assertEquals("likes jazz", memory.getMemories().get("123456789012345678"));

        tools.addMemory("<@!123456789012345678>", "plays guitar");
        assertEquals("likes jazz\nplays guitar", memory.getMemories().get("123456789012345678"));
    }

    @Test
    void updateAndAddMemoryRejectInvalidUserIdOrNonMember() {
        InMemoryBotMemory memory = new InMemoryBotMemory();
        Set<String> guildMembers = Set.of("123456789012345678");
        MemoryTools tools = MemoryTools.from(memory, guildMembers::contains);

        assertThrows(IllegalArgumentException.class, () -> tools.updateMemory("alice", "likes jazz"));
        assertThrows(IllegalArgumentException.class, () -> tools.addMemory("12345", "plays guitar"));
        assertThrows(IllegalArgumentException.class, () -> tools.updateMemory("987654321098765432", "not in guild"));
        assertThrows(IllegalArgumentException.class, () -> tools.addMemory("987654321098765432", "not in guild"));
        assertTrue(memory.getMemories().isEmpty());
    }
}

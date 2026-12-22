package me.rainma22.Raymond.dataop.controller;

import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BotMemoryControllerTest {

    @Test
    void addMessageCreatesEmptyMemoryWithoutOverwritingExisting() {
        BotMemoryController controller = new BotMemoryController();
        long guildId = 123456789012345678L;

        controller.addMessage(guildId, UserMessage.from("first"));
        assertEquals(Map.of(), controller.getMemories(guildId));

        controller.saveMemories(guildId, Map.of("alice", "likes jazz"));
        controller.addMessage(guildId, UserMessage.from("second"));

        assertEquals(Map.of("alice", "likes jazz"), controller.getMemories(guildId));
        assertEquals(2, controller.getMessages(guildId, 10).size());
    }
}

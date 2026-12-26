package me.rainma22.raymond.dataop.controller;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import me.rainma22.raymond.dataop.controller.BotMemoryController;
import me.rainma22.raymond.dataop.model.MessageModel;
import me.rainma22.raymond.dataop.repository.LanguageInteractionRepository;
import me.rainma22.raymond.options.DBOptions;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BotMemoryControllerTest {

    private static BotMemoryController newController(int nConnections) throws Exception {
        DBOptions options = new DBOptions();
        options.setUrl("jdbc:h2:mem:controller_test_" + UUID.randomUUID());
        options.setNConnections(nConnections);
        return new BotMemoryController(new LanguageInteractionRepository(options));
    }

    @Test
    void addMessageCreatesEmptyMemoryWithoutOverwritingExisting() throws Exception {
        BotMemoryController controller = newController(1);
        long guildId = 123456789012345678L;

        controller.addMessage(guildId, UserMessage.from("first"));
        assertEquals(Map.of(), controller.getMemories(guildId));

        controller.saveMemories(guildId, Map.of("alice", "likes jazz"));
        controller.addMessage(guildId, UserMessage.from("second"));

        assertEquals(Map.of("alice", "likes jazz"), controller.getMemories(guildId));
        assertEquals(2, controller.getMessages(guildId, 10).size());
    }

    @Test
    void getMemoriesReturnsEmptyMapWhenGuildMissing() throws Exception {
        BotMemoryController controller = newController(1);

        assertTrue(controller.getMemory(999L).isEmpty());
        assertEquals(Map.of(), controller.getMemories(999L));
    }

    @Test
    void saveAndReloadMemories() throws Exception {
        BotMemoryController controller = newController(1);
        long guildId = 111L;

        controller.saveMemories(guildId, Map.of("k1", "v1", "k2", "v2"));
        assertEquals(Map.of("k1", "v1", "k2", "v2"), controller.getMemories(guildId));

        controller.saveMemories(guildId, Map.of("k1", "updated"));
        assertEquals(Map.of("k1", "updated"), controller.getMemories(guildId));
    }

    @Test
    void addMessagesAndGetMessagesPreservesOrderAndLimit() throws Exception {
        BotMemoryController controller = newController(1);
        long guildId = 222L;

        controller.addMessages(guildId, List.of(
                new MessageModel(0L, UserMessage.from("hello")),
                new MessageModel(0L, AiMessage.from("hi")),
                new MessageModel(0L, UserMessage.from("how are you"))));

        List<ChatMessage> messages = controller.getMessages(guildId, 2);
        assertEquals(2, messages.size());
        assertEquals("hi", ((AiMessage) messages.get(0)).text());
        assertEquals("how are you", ((UserMessage) messages.get(1)).singleText());
    }

    @Test
    void cleanupMessagesRemovesOldestPerGuild() throws Exception {
        BotMemoryController controller = newController(1);
        long guildA = 333L;
        long guildB = 334L;

        controller.addMessage(guildA, UserMessage.from("a1"));
        controller.addMessage(guildA, UserMessage.from("a2"));
        controller.addMessage(guildA, UserMessage.from("a3"));
        controller.addMessage(guildB, UserMessage.from("b1"));
        controller.addMessage(guildB, UserMessage.from("b2"));

        assertEquals(3, controller.cleanupMessages(1));
        assertEquals("a3", ((UserMessage) controller.getMessages(guildA, 10).get(0)).singleText());
        assertEquals("b2", ((UserMessage) controller.getMessages(guildB, 10).get(0)).singleText());
    }

    @Test
    void controllersWithDifferentDbUrlsAreIsolated() throws Exception {
        BotMemoryController controllerA = newController(1);
        BotMemoryController controllerB = newController(1);
        long guildId = 444L;

        controllerA.saveMemories(guildId, Map.of("env", "A"));
        controllerA.addMessage(guildId, UserMessage.from("message A"));

        assertEquals(Map.of("env", "A"), controllerA.getMemories(guildId));
        assertEquals(1, controllerA.getMessages(guildId, 10).size());

        assertEquals(Map.of(), controllerB.getMemories(guildId));
        assertTrue(controllerB.getMessages(guildId, 10).isEmpty());
    }
}

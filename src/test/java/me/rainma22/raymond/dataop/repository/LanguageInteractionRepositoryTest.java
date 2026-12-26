package me.rainma22.raymond.dataop.repository;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import me.rainma22.raymond.dataop.model.MemoryModel;
import me.rainma22.raymond.dataop.model.MessageModel;
import me.rainma22.raymond.dataop.repository.LanguageInteractionRepository;
import me.rainma22.raymond.options.DBOptions;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageInteractionRepositoryTest {

    private static LanguageInteractionRepository newRepo(int nConnections) throws Exception {
        DBOptions options = new DBOptions();
        options.setUrl("jdbc:h2:mem:repo_test_" + UUID.randomUUID());
        options.setNConnections(nConnections);
        return new LanguageInteractionRepository(options);
    }

    @Test
    void fromGuildIdReturnsEmptyWhenMissing() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);

        assertEquals(Optional.empty(), repo.fromGuildId(100L));
    }

    @Test
    void saveAndOverwriteMemory() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);
        long guildId = 200L;

        repo.saveMemory(new MemoryModel(guildId, Map.of("alice", "likes jazz")));
        assertEquals(Map.of("alice", "likes jazz"), repo.fromGuildId(guildId).orElseThrow().memories());

        repo.saveMemory(new MemoryModel(guildId, Map.of("alice", "likes rock", "bob", "plays chess")));
        assertEquals(
                Map.of("alice", "likes rock", "bob", "plays chess"),
                repo.fromGuildId(guildId).orElseThrow().memories());
    }

    @Test
    void createEmptyMemoryIfAbsentDoesNotOverwriteExisting() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);
        long guildId = 300L;

        repo.createEmptyMemoryIfAbsent(guildId);
        assertEquals(Map.of(), repo.fromGuildId(guildId).orElseThrow().memories());

        repo.saveMemory(new MemoryModel(guildId, Map.of("topic", "coffee")));
        repo.createEmptyMemoryIfAbsent(guildId);
        assertEquals(Map.of("topic", "coffee"), repo.fromGuildId(guildId).orElseThrow().memories());
    }

    @Test
    void addAndGetMessagesRespectsOrderAndLimit() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);
        long guildId = 400L;
        repo.createEmptyMemoryIfAbsent(guildId);

        repo.addMessages(guildId, List.of(
                new MessageModel(0L, UserMessage.from("m1")),
                new MessageModel(0L, AiMessage.from("m2")),
                new MessageModel(0L, UserMessage.from("m3"))));

        List<MessageModel> latestTwo = repo.getMessagesfromGuildId(guildId, 2);
        assertEquals(2, latestTwo.size());
        assertEquals("m2", ((AiMessage) latestTwo.get(0).chatMessage()).text());
        assertEquals("m3", ((UserMessage) latestTwo.get(1).chatMessage()).singleText());
        assertTrue(latestTwo.get(0).id() < latestTwo.get(1).id());
    }

    @Test
    void cleanupMessagesRetainsMostRecentPerGuild() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);
        long guildA = 500L;
        long guildB = 501L;
        repo.createEmptyMemoryIfAbsent(guildA);
        repo.createEmptyMemoryIfAbsent(guildB);

        repo.addMessages(guildA, List.of(
                new MessageModel(0L, UserMessage.from("a1")),
                new MessageModel(0L, UserMessage.from("a2")),
                new MessageModel(0L, UserMessage.from("a3"))));
        repo.addMessages(guildB, List.of(
                new MessageModel(0L, UserMessage.from("b1")),
                new MessageModel(0L, UserMessage.from("b2"))));

        int deleted = repo.cleanupMessages(1);
        assertEquals(3, deleted);

        List<ChatMessage> remainingA = repo.getMessagesfromGuildId(guildA, 10).stream()
                .map(MessageModel::chatMessage)
                .toList();
        List<ChatMessage> remainingB = repo.getMessagesfromGuildId(guildB, 10).stream()
                .map(MessageModel::chatMessage)
                .toList();

        assertEquals(1, remainingA.size());
        assertEquals("a3", ((UserMessage) remainingA.get(0)).singleText());
        assertEquals(1, remainingB.size());
        assertEquals("b2", ((UserMessage) remainingB.get(0)).singleText());
    }

    @Test
    void cleanupMessagesWithZeroDeletesAll() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);
        long guildId = 600L;
        repo.createEmptyMemoryIfAbsent(guildId);
        repo.addMessages(guildId, List.of(
                new MessageModel(0L, UserMessage.from("one")),
                new MessageModel(0L, UserMessage.from("two"))));

        assertEquals(2, repo.cleanupMessages(0));
        assertTrue(repo.getMessagesfromGuildId(guildId, 10).isEmpty());
    }

    @Test
    void cleanupMessagesWithNegativeThrows() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);

        assertThrows(IllegalArgumentException.class, () -> repo.cleanupMessages(-1));
    }

    @Test
    void multipleRepositoriesWithDifferentDbUrlsAreIsolated() throws Exception {
        LanguageInteractionRepository repoA = newRepo(1);
        LanguageInteractionRepository repoB = newRepo(1);
        long guildId = 700L;

        repoA.saveMemory(new MemoryModel(guildId, Map.of("source", "dbA")));
        repoA.addMessages(guildId, List.of(new MessageModel(0L, UserMessage.from("only in A"))));

        assertEquals(Map.of("source", "dbA"), repoA.fromGuildId(guildId).orElseThrow().memories());
        assertEquals(1, repoA.getMessagesfromGuildId(guildId, 10).size());

        assertEquals(Optional.empty(), repoB.fromGuildId(guildId));
        assertTrue(repoB.getMessagesfromGuildId(guildId, 10).isEmpty());
    }

    @Test
    void singleConnectionPoolIsNotExhaustedAcrossRepeatedOperations() throws Exception {
        LanguageInteractionRepository repo = newRepo(1);
        long guildId = 800L;

        for (int i = 0; i < 10; i++) {
            repo.createEmptyMemoryIfAbsent(guildId);
            repo.saveMemory(new MemoryModel(guildId, Map.of("iter", String.valueOf(i))));
            assertEquals(String.valueOf(i), repo.fromGuildId(guildId).orElseThrow().memories().get("iter"));
            repo.addMessages(guildId, List.of(new MessageModel(0L, UserMessage.from("msg-" + i))));
            assertEquals(Math.min(i + 1, 5), repo.getMessagesfromGuildId(guildId, 5).size());
        }
        assertEquals(5, repo.cleanupMessages(5));
    }
}

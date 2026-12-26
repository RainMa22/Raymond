package me.rainma22.raymond.dataop.controller;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import dev.langchain4j.data.message.ChatMessage;
import me.rainma22.raymond.dataop.exception.DataInitializationException;
import me.rainma22.raymond.dataop.exception.MemoryAccessException;
import me.rainma22.raymond.dataop.exception.MessageAccessException;
import me.rainma22.raymond.dataop.model.MemoryModel;
import me.rainma22.raymond.dataop.model.MessageModel;
import me.rainma22.raymond.dataop.repository.LanguageInteractionRepository;

public class BotMemoryController {
    private final LanguageInteractionRepository repository;

    public BotMemoryController() {
        this(createDefaultRepository());
    }

    public BotMemoryController(LanguageInteractionRepository repository) {
        this.repository = repository;
    }

    private static LanguageInteractionRepository createDefaultRepository() {
        try {
            return new LanguageInteractionRepository();
        } catch (SQLException e) {
            throw new DataInitializationException("Failed to initialize LanguageInteractionRepository", e);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new DataInitializationException("Failed to initialize LanguageInteractionRepository", ie);
        }
    }

    public Optional<MemoryModel> getMemory(long guildId) {
        try {
            return repository.fromGuildId(guildId);
        } catch (SQLException e) {
            throw new MemoryAccessException("Failed to load memory for guild " + guildId, e);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new MemoryAccessException("Failed to load memory for guild " + guildId, ie);
        }
    }

    public Map<String, String> getMemories(long guildId) {
        return getMemory(guildId)
                .map(MemoryModel::memories)
                .orElseGet(HashMap::new);
    }

    public void saveMemories(long guildId, Map<String, String> memories) {
        try {
            repository.saveMemory(new MemoryModel(guildId, memories));
        } catch (SQLException e) {
            throw new MemoryAccessException("Failed to save memories for guild " + guildId, e);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new MemoryAccessException("Failed to save memories for guild " + guildId, ie);
        }
    }

    public void addMessage(long guildId, ChatMessage message) {
        addMessage(guildId, new MessageModel(0L, message));
    }

    public void addMessage(long guildId, MessageModel message) {
        addMessages(guildId, List.of(message));
    }

    public void addMessages(long guildId, List<MessageModel> messages) {
        try {
            repository.createEmptyMemoryIfAbsent(guildId);
            repository.addMessages(guildId, messages);
        } catch (SQLException e) {
            throw new MessageAccessException("Failed to add messages for guild " + guildId, e);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new MessageAccessException("Failed to add messages for guild " + guildId, ie);
        }
    }

    public List<ChatMessage> getMessages(long guildId, int maxMessages) {
        try {
            List<ChatMessage> result = new ArrayList<>();
            for (var msgModel : repository.getMessagesfromGuildId(guildId, maxMessages)) {
                result.add(msgModel.chatMessage());
            }
            return result;
        } catch (SQLException e) {
            throw new MessageAccessException("Failed to load messages for guild " + guildId, e);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new MessageAccessException("Failed to load messages for guild " + guildId, ie);
        }
    }

    public int cleanupMessages(int maxMessages) {
        try {
            return repository.cleanupMessages(maxMessages);
        } catch (SQLException e) {
            throw new MessageAccessException("Failed to clean up messages (maxMessages=" + maxMessages + ")", e);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new MessageAccessException("Failed to clean up messages (maxMessages=" + maxMessages + ")", ie);
        }
    }
}

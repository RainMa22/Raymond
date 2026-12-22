package me.rainma22.Raymond.dataop.controller;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import dev.langchain4j.data.message.ChatMessage;
import me.rainma22.Raymond.dataop.model.MemoryModel;
import me.rainma22.Raymond.dataop.model.MessageModel;
import me.rainma22.Raymond.dataop.repository.LanguageInteractionRepository;
import me.rainma22.Raymond.llm.memory.BotMemory;
import me.rainma22.Raymond.llm.memory.DBBotMemory;

public class BotMemoryController {
    private final LanguageInteractionRepository repository;

    public BotMemoryController() throws SQLException {
        this(new LanguageInteractionRepository());
    }

    public BotMemoryController(LanguageInteractionRepository repository) {
        this.repository = repository;
    }

    public Optional<MemoryModel> getMemory(long guildId) throws SQLException {
        return repository.fromGuildId(guildId);
    }

    public Optional<BotMemory> getBotMemory(long guildId, int maxMessages) throws SQLException {
        Optional<MemoryModel> modelOpt = repository.fromGuildId(guildId);
        if (modelOpt.isEmpty()) {
            return Optional.empty();
        }
        BotMemory memory = new BotMemory(modelOpt.get().memories(), maxMessages);
        repository.getMessagesfromGuildId(guildId, maxMessages).forEach(memory::addMessage);
        return Optional.of(memory);
    }

    public Map<String, String> getMemories(long guildId) throws SQLException {
        return repository.fromGuildId(guildId)
                .map(MemoryModel::memories)
                .orElseGet(HashMap::new);
    }

    public void saveBotMemory(long guildId, BotMemory memory) throws SQLException {
        repository.saveMemory(new MemoryModel(guildId, memory.getMemories()));
    }

    public void saveBotMemory(long guildId, DBBotMemory memory) throws SQLException {
        repository.saveMemory(new MemoryModel(guildId, memory.getMemories()));
    }

    public void saveMemories(long guildId, Map<String, String> memories) throws SQLException {
        repository.saveMemory(new MemoryModel(guildId, memories));
    }

    public void addMessage(long guildId, ChatMessage message) throws SQLException {
        addMessage(guildId, new MessageModel(0L, message));
    }

    public void addMessage(long guildId, MessageModel message) throws SQLException {
        repository.addMessages(guildId, List.of(message));
    }

    public void addMessages(long guildId, List<MessageModel> messages) throws SQLException {
        repository.addMessages(guildId, messages);
    }

    public List<MessageModel> getMessages(long guildId, int maxMessages) throws SQLException {
        return repository.getMessagesfromGuildId(guildId, maxMessages);
    }

    public int cleanupMessages(int maxMessages) throws SQLException {
        return repository.cleanupMessages(maxMessages);
    }
}

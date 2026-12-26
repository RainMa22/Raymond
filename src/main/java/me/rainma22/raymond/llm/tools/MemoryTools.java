package me.rainma22.raymond.llm.tools;

import java.util.function.Predicate;

import org.json.JSONObject;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import me.rainma22.raymond.debug.Debugger;
import me.rainma22.raymond.llm.memory.AbstractBotMemory;
import net.dv8tion.jda.api.entities.Guild;

public class MemoryTools {
    private static final Debugger debug = Debugger.getInstance();
    private AbstractBotMemory memories;
    private final Predicate<String> memberValidator;
    private MemoryTools(AbstractBotMemory memory, Predicate<String> memberValidator) {
        this.memories = memory;
        this.memberValidator = memberValidator;
    }

    public static MemoryTools from(AbstractBotMemory memory, Guild guild) {
        return new MemoryTools(memory, userId -> UserIdValidator.isValidMember(guild, userId));
    }

    static MemoryTools from(AbstractBotMemory memory, Predicate<String> memberValidator) {
        return new MemoryTools(memory, memberValidator);
    }

    private String requireValidGuildUserId(String userId) {
        String validUserId = UserIdValidator.requireValid(userId);
        if (!memberValidator.test(validUserId)) {
            throw new IllegalArgumentException(
                    "Invalid userId '" + validUserId + "': could not retrieve a member from the guild.");
        }
        return validUserId;
    }

    public void updateMemoryJson(JSONObject json) {
        updateMemory(json.getString("userId"),
                json.getString("description"));
        debug.log("Updated memory: ", new JSONObject(memories).toString(4));
    }

    @Tool("Sets the memory for the given user \n WARNING: Overrides the existing personality description of the user")
    public void updateMemory(
            @P(name = "userId", description = "the user's Discord snowflake ID or mention") String userId,
            @P(name = "description", description = "the user's memory description") String personality) {
        String validUserId = requireValidGuildUserId(userId);
        var mem = memories.getMemories();
        mem.put(validUserId, personality);
        memories.setMemories(mem);
    }

    public void addMemoryJson(JSONObject json) {
        addMemory(json.getString("userId"),
                json.getString("descriptionToAdd"));
    }

    @Tool("Add the personality description for the given user.")
    public void addMemory(
            @P(name = "userId", description = "the user's Discord snowflake ID or mention") String userId,
            @P(name = "descriptionToAdd", description = "additional personality description to add to the user") String memoryToAdd) {
        // var model = new ModelSelector().getModel().orElse(null);
        String validUserId = requireValidGuildUserId(userId);
        String memory = memories.getMemories().get(validUserId);
        String descriptionsToJoin = String.join("\n", memory, memoryToAdd);
        updateMemory(validUserId, descriptionsToJoin);
    }
}

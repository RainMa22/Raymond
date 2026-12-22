package me.rainma22.Raymond.llm.tools;

import org.json.JSONObject;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import me.rainma22.Raymond.llm.memory.BotMemory;

public class DecriptionTools {
    BotMemory memories;

    private DecriptionTools(BotMemory memory) {
        memories = memory;
    }

    public static DecriptionTools from(BotMemory memory) {
        return new DecriptionTools(memory);
    }

    public void updateMemoryJson(JSONObject json) {
        updateMemory(json.getString("userId"),
                json.getString("description"));
        System.out.println(new JSONObject(memories).toString(4));
    }

    @Tool("Sets the memory for the given user \n WARNING: Overrides the existing personality description of the user")
    public void updateMemory(
            @P(name = "userId", description = "the user's handle") String userId,
            @P(name = "description", description = "the user's memory description") String personality) {
        memories.getMemories().put(userId, personality);
    }

    public void addMemoryJson(JSONObject json) {
        addMemory(json.getString("userId"),
                json.getString("descriptionToAdd"));
    }

    @Tool("Add the personality description for the given user.")
    public void addMemory(
            @P(name = "userId", description = "the user's handle") String userId,
            @P(name = "descriptionToAdd", description = "additional personality description to add to the user") String memoryToAdd) {
        // var model = new ModelSelector().getModel().orElse(null);

        String memory = memories.getMemories().get(userId);
        String descriptionsToJoin = String.join("\n", memory, memoryToAdd);
        updateMemory(userId, descriptionsToJoin);
    }
}

package me.rainma22.raymond.options;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import me.rainma22.raymond.utils.TextCommon;

class PersonaOptionsTest {

    @Test
    void loadOrCreateWritesDefaultsAndLoadsOverrides(@TempDir Path tempDir) throws Exception {
        Path optionsFile = tempDir.resolve("personaOptions.json");

        PersonaOptions created = PersonaOptions.loadOrCreate(optionsFile);
        assertTrue(Files.exists(optionsFile));
        assertEquals("Raymond", created.getPersonaName());
        assertEquals("./settings/system_prompt.txt", created.getSystemPromptFile());

        String customJson = """
                {
                    "personaName": "DJ Nova",
                    "systemPromptFile": "./custom_prompt.txt"
                }
                """;
        Files.writeString(optionsFile, customJson);

        PersonaOptions loaded = PersonaOptions.loadOrCreate(optionsFile);
        assertEquals("DJ Nova", loaded.getPersonaName());
        assertEquals("./custom_prompt.txt", loaded.getSystemPromptFile());
    }

    @Test
    void getSystemPromptCreatesDefaultAndReadsExisting(@TempDir Path tempDir) throws Exception {
        Path promptFile = tempDir.resolve("nested/prompt.txt");
        PersonaOptions options = new PersonaOptions();
        options.setSystemPromptFile(promptFile.toString());

        String initial = options.getSystemPrompt();
        assertEquals(TextCommon.SYSTEM_PROMPT, initial);
        assertTrue(Files.exists(promptFile));

        Files.writeString(promptFile, "Custom system prompt");
        assertEquals("Custom system prompt", options.getSystemPrompt());
    }

    @Test
    void llmOptionsHasDefaultPersonaFileLocationAndIgnoresLegacySystemPromptFile() {
        LLMOptions defaults = new LLMOptions();
        assertEquals("./settings/personaOptions.json", defaults.getPersonaFileLocation());

        String legacyJson = """
                {
                    "mode": "openai",
                    "systemPromptFile": "./settings/system_prompt.txt"
                }
                """;
        LLMOptions parsed = JSONObject.fromJson(legacyJson, LLMOptions.class);
        assertEquals("openai", parsed.getMode());
        assertEquals("./settings/personaOptions.json", parsed.getPersonaFileLocation());
    }
}

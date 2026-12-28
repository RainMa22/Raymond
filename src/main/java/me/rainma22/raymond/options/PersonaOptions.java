package me.rainma22.raymond.options;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONPropertyIgnore;

import me.rainma22.raymond.debug.Debugger;
import me.rainma22.raymond.utils.TextCommon;

public class PersonaOptions {
    private static PersonaOptions personaOptions;

    private String personaName = "Raymond";
    private String systemPromptFile = "./settings/system_prompt.txt";

    public PersonaOptions() {
    }

    public static PersonaOptions getPersonaOptions() {
        if (personaOptions == null) {
            personaOptions = loadOrCreate(getOptionPath());
        }
        return personaOptions;
    }

    private static Path getOptionPath() {
        return Path.of(GlobalOptions.getGlobalOptions().getLLM().getPersonaFileLocation());
    }

    public static PersonaOptions loadOrCreate(Path filePath) {
        if (!Files.exists(filePath)) {
            PersonaOptions defaults = new PersonaOptions();
            try {
                defaults.saveToFile(filePath);
            } catch (IOException ex) {
                System.err.printf("Unable to create File %s\n", filePath);
            }
            return defaults;
        }
        try {
            return loadFromFile(filePath);
        } catch (IOException ex) {
            throw new RuntimeException("Unable to read File " + filePath, ex);
        }
    }

    public String getPersonaName() {
        return personaName;
    }

    public void setPersonaName(String personaName) {
        this.personaName = personaName;
    }

    public String getSystemPromptFile() {
        return systemPromptFile;
    }

    public void setSystemPromptFile(String systemPromptFile) {
        this.systemPromptFile = systemPromptFile;
    }

    @JSONPropertyIgnore
    public String getSystemPrompt() {
        try {
            Path promptFile = Path.of(getSystemPromptFile());
            if (Files.notExists(promptFile)) {
                Path parent = promptFile.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.writeString(promptFile, TextCommon.SYSTEM_PROMPT);
                return TextCommon.SYSTEM_PROMPT;
            }
            return Files.readString(promptFile);
        } catch (IOException ie) {
            Debugger.getInstance().warn("cannot read from configured system prompt file, using default", ie);
            return TextCommon.SYSTEM_PROMPT;
        }
    }

    @JSONPropertyIgnore
    private void saveToFile(Path filePath) throws IOException {
        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(filePath, new JSONObject(this).toString(4));
    }

    @JSONPropertyIgnore
    private static PersonaOptions loadFromFile(Path filePath) throws IOException {
        try {
            return JSONObject.fromJson(Files.readString(filePath), PersonaOptions.class);
        } catch (JSONException ex) {
            throw new IOException("Error when parsing JSON, try backing up the old config and regenerating a new one.",
                    ex);
        }
    }

    public void save() throws IOException {
        saveToFile(getOptionPath());
    }
}

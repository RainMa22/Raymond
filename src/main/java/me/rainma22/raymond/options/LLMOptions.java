package me.rainma22.raymond.options;

import org.json.JSONPropertyName;

public class LLMOptions {
    private String mode = "openai";
    private String base_url = "not enabled";
    private String api_key = "not enabled";
    private String model = "not enabled";
    private String effort = "none";
    private String personaFileLocation = "./settings/personaOptions.json";

    private DBOptions memory = new DBOptions();

    public LLMOptions() {
    }

    @JSONPropertyName("mode")
    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    @JSONPropertyName("base_url")
    public String getBaseUrl() {
        return base_url;
    }

    public void setBaseUrl(String base_url) {
        this.base_url = base_url;
    }

    @JSONPropertyName("api_key")
    public String getAPIKey() {
        return api_key;
    }

    public void setAPIKey(String api_key) {
        this.api_key = api_key;
    }

    @JSONPropertyName("model")
    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getEffort() {
        return effort;
    }

    public void setEffort(String effort) {
        this.effort = effort;
    }

    public String getPersonaFileLocation() {
        return personaFileLocation;
    }

    public void setPersonaFileLocation(String personaFileLocation) {
        this.personaFileLocation = personaFileLocation;
    }

    @JSONPropertyName("memory")
    public DBOptions getMemory() {
        return memory;
    }

    public void setMemory(DBOptions memory) {
        this.memory = memory;
    }
}

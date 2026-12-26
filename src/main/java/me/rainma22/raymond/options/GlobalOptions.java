package me.rainma22.raymond.options;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONPropertyIgnore;
import org.json.JSONPropertyName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class GlobalOptions {
    private static GlobalOptions globalOptions;
    public static final Path OPTION_PATH = Path.of(".", "settings", "botSettings.json");

    private String api_key = "";
    private String ffmpeg_path = "ffmpeg";
    private Integer cache_size = 2500;
    private Integer num_retries = 50;
    private String preferred_encoding_in = "opus";
    private Double preferred_bitrate_kbs_in = 64.0;
    private LLMOptions llm = new LLMOptions();
    private CachingOptions internalCaching = new CachingOptions();

    public GlobalOptions() {
    }

    public static GlobalOptions getGlobalOptions() {
        if (globalOptions == null) {
            globalOptions = loadOrCreate(OPTION_PATH);
        }
        return globalOptions;
    }

    private static GlobalOptions loadOrCreate(Path filePath) {
        if (!Files.exists(filePath)) {
            GlobalOptions defaults = new GlobalOptions();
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

    @JSONPropertyName("ffmpeg_path")
    public String getFFmpegPath() {
        return ffmpeg_path;
    }

    public void setFFmpegPath(String ffmpeg_path) {
        this.ffmpeg_path = ffmpeg_path;
    }

    @JSONPropertyName("api_key")
    public String getAPIKey() {
        return api_key;
    }

    public void setAPIKey(String api_key) {
        this.api_key = api_key;
    }

    @JSONPropertyName("cache_size")
    public Integer getCacheSize() {
        return cache_size;
    }

    public void setCacheSize(Integer cache_size) {
        this.cache_size = cache_size;
    }

    @JSONPropertyName("num_retries")
    public Integer getNumRetries() {
        return num_retries;
    }

    public void setNumRetries(Integer num_retries) {
        this.num_retries = num_retries;
    }

    @JSONPropertyName("preferred_encoding_in")
    public String getPreferredEncodingIn() {
        return preferred_encoding_in;
    }

    public void setPreferredEncodingIn(String preferred_encoding_in) {
        this.preferred_encoding_in = preferred_encoding_in;
    }

    @JSONPropertyName("preferred_bitrate_kbs_in")
    public Double getPreferredInBitrate_kbs() {
        return preferred_bitrate_kbs_in;
    }

    public void setPreferredInBitrate_kbs(Double preferred_bitrate_kbs_in) {
        this.preferred_bitrate_kbs_in = preferred_bitrate_kbs_in;
    }

    @JSONPropertyName("llm")
    public LLMOptions getLLM() {
        return llm;
    }

    public void setLLM(LLMOptions llm) {
        this.llm = llm;
    }

    @JSONPropertyIgnore
    private void saveToFile(Path filePath) throws IOException {
        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(filePath, new JSONObject(this).toString(4));
    }

    public CachingOptions getInternalCaching() {
        return internalCaching;
    }

    public void setInternalCaching(CachingOptions caching) {
        this.internalCaching = caching;
    }

    @JSONPropertyIgnore
    private static GlobalOptions loadFromFile(Path filePath) throws IOException {
        try {
            return JSONObject.fromJson(Files.readString(filePath), GlobalOptions.class);
        } catch (JSONException ex) {
            throw new IOException("Error when parsing JSON, try backing up the old config and regenerating a new one.",
                    ex);
        }
    }

    public void save() throws IOException {
        saveToFile(OPTION_PATH);
    }
}
package me.rainma22.Raymond.llm;

import java.util.Map;
import java.util.Optional;

import org.json.JSONObject;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import me.rainma22.Raymond.Utils.URIUtils;
import me.rainma22.Raymond.options.GlobalOptions;

public class ModelSelector {
    public static final String OPENAI = "openai";
    public static final String GEMINI = "gemini";
    // TOOD: public static final String ANTHROPIC = "anthropic";

    public Optional<ChatModel> getModel(String mode, String baseUrl, String apiKey, String model) {
        System.out.println(
                new JSONObject(Map.of(
                        "mode", mode,
                        "baseUrl", baseUrl,
                        "model", model)));
        if (!URIUtils.isURIValid(baseUrl))
            return Optional.empty();

        switch (mode.toLowerCase()) {
            case OPENAI:
                return Optional.of(OpenAiChatModel.builder()
                        .apiKey(apiKey)
                        .baseUrl(baseUrl)
                        .modelName(model)
                        .build());
            case GEMINI:
                return Optional.of(GoogleAiGeminiChatModel.builder()
                        .apiKey(apiKey)
                        .baseUrl(baseUrl)
                        .modelName(model)
                        .build());
            default:
                return Optional.empty();
        }
    }

    public Optional<ChatModel> getModel() {
        GlobalOptions globalOptions = GlobalOptions.getGlobalOptions();
        return getModel(globalOptions.getLLMMode(),globalOptions.getLLMBaseUrl(), globalOptions.getLLMAPIKey(),globalOptions.getLLMModel());
    }

}

package me.rainma22.Raymond.llm;

import java.util.Optional;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GeminiThinkingConfig;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import me.rainma22.Raymond.Debug.Debugger;
import me.rainma22.Raymond.Utils.URIUtils;
import me.rainma22.Raymond.options.GlobalOptions;
import me.rainma22.Raymond.options.LLMOptions;

public class ModelSelector {
    private static final Debugger debug = Debugger.getInstance();
    public static final String OPENAI = "openai";
    public static final String GEMINI = "gemini";
    // TOOD: public static final String ANTHROPIC = "anthropic";

    public Optional<ChatModel> getModel(LLMOptions options) {
        var baseUrl = options.getBaseUrl();
        var mode = options.getMode();
        var apiKey = options.getAPIKey();
        var model = options.getModel();
        var effort = options.getEffort();
        if (!URIUtils.isURIValid(baseUrl))
            return Optional.empty();

        switch (mode.toLowerCase()) {
            case OPENAI:
                return Optional.of(OpenAiChatModel.builder()
                        .apiKey(apiKey)
                        .baseUrl(baseUrl)
                        .modelName(model)
                        .reasoningEffort(effort)
                        .build());
            case GEMINI:
                return Optional.of(GoogleAiGeminiChatModel.builder()
                        .apiKey(apiKey)
                        .baseUrl(baseUrl)
                        .thinkingConfig(GeminiThinkingConfig.builder()
                            .thinkingLevel(effort)
                        .build())
                        .modelName(model)
                        .build());
            default:
                debug.log("Unknown LLM mode: " + mode + ", disabling LLM features.");
                return Optional.empty();
        }
    }

    public Optional<ChatModel> getModel() {
        LLMOptions llmOpts = GlobalOptions.getGlobalOptions().getLLM();
        return getModel(llmOpts);
    }

}

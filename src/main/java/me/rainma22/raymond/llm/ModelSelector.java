package me.rainma22.raymond.llm;

import java.util.Optional;

import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.anthropic.AnthropicChatRequestParameters;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GeminiThinkingConfig;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import me.rainma22.raymond.debug.Debugger;
import me.rainma22.raymond.options.GlobalOptions;
import me.rainma22.raymond.options.LLMOptions;
import me.rainma22.raymond.utils.URIUtils;

public class ModelSelector {
    private static final Debugger debug = Debugger.getInstance();
    public static final String OPENAI = "openai";
    public static final String GEMINI = "gemini";
    public static final String ANTHROPIC = "anthropic";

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
            case ANTHROPIC:
                String thinkingType = effort.equalsIgnoreCase("none") ? "disabled" : "enabled";
                Integer reasoningTokens = switch (effort.toLowerCase()) {
                    default -> thinkingType.equals("disabled") ? null : 2048;
                    case "low" -> 1024;
                    case "medium" -> 2048;
                    case "high" -> 4096;
                    case "xhigh" -> 8192;
                    case "max" -> 65536;
                };
                return Optional.of(AnthropicChatModel.builder()
                        .apiKey(apiKey)
                        .baseUrl(baseUrl)
                        .thinkingType(thinkingType)
                        .thinkingBudgetTokens(reasoningTokens)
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

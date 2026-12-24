package me.rainma22.Raymond.llm.helpers;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.json.JSONObject;

import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.TextContent;

public class ContentFunction {
    public static Function<String, List<Content>> wrap(Consumer<JSONObject> consumer) {
        Function<JSONObject, String> fun = (json) -> {
            try {
                consumer.accept(json);
                return "Sucesss";
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
        return wrap(fun);
    }

    public static Function<String, List<Content>> wrap(Function<JSONObject, String> func) {
        return (str) -> {
            try {
                return List.of(TextContent.from(func.apply(new JSONObject(str))));
            } catch (Exception e) {
                return List.of(TextContent.from("Failed: " + e.toString() + e.getMessage()));
            }
        };
    }
}

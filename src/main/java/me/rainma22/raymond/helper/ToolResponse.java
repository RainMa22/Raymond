package me.rainma22.raymond.helper;

import me.rainma22.raymond.elicitation.Elicitation;

public class ToolResponse<T> {
    private final String response;
    private final Elicitation<T, String> elicitation;

    public ToolResponse(String response) {
        this(response, null);
    }

    public ToolResponse(String response, Elicitation<T, String> elicitation) {
        this.response = response;
        this.elicitation = elicitation;
    }

    public String getResponse() {
        return response;
    }

    public Elicitation<T, String> getElicitation() {
        return elicitation;
    }

    public boolean hasElicitation() {
        return elicitation != null;
    }
}

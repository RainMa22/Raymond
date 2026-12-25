package me.rainma22.Raymond.elicitation;

/**
 * Represents a structured request to elicit a choice or confirmation
 * from either a Discord user or an LLM.
 *
 * @param <T> context or event type passed to the selected callback
 */
public abstract class Elicitation<T> {
    protected Elicitation() {
    }
}

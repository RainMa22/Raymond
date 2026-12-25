package me.rainma22.Raymond.elicitation;

import java.util.function.Function;

/**
 * Represents a structured request to elicit a response from either a user or an LLM,
 * optionally producing a result.
 *
 * @param <T> input type provided by the user or LLM
 * @param <R> result type produced when handling the response
 */
public abstract class Elicitation<T, R> implements Function<T, R> {
    protected Elicitation() {
    }

    public abstract <V> V accept(ElicitationVisitor<R, V> visitor);
}

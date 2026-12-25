package me.rainma22.Raymond.elicitation;

import java.util.function.Function;

/**
 * Represents a structured request to elicit a response from either a user or an LLM,
 * producing an {@link ElicitationResult}.
 *
 * @param <T> input type provided by the user or LLM
 * @param <R> value type carried by the returned {@link ElicitationResult}
 */
public abstract class Elicitation<T, R> implements Function<T, ElicitationResult<R>> {
    protected Elicitation() {
    }

    public abstract <V> V accept(ElicitationVisitor<R, V> visitor);
}

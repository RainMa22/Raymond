package me.rainma22.Raymond.elicitation;

/**
 * Represents the outcome of evaluating a single step in an {@link Elicitation}.
 *
 * @param <R> value type returned for the completed step
 */
public interface ElicitationResult<R> {
    R getValue();

    boolean isFinal();
}

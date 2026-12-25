package me.rainma22.Raymond.elicitation;

/**
 * Represents the terminal result of an {@link Elicitation}.
 *
 * @param <R> value type returned for the completed step
 */
public class ElicitationFinalResult<R> implements ElicitationResult<R> {
    private final R value;

    public ElicitationFinalResult(R value) {
        this.value = value;
    }

    @Override
    public R getValue() {
        return value;
    }

    @Override
    public boolean isFinal() {
        return true;
    }
}

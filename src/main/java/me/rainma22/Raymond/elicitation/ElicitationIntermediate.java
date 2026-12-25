package me.rainma22.Raymond.elicitation;

/**
 * Represents a non-terminal step in an {@link Elicitation} that carries a follow-up elicitation.
 *
 * @param <R> value type returned for the completed step
 */
public class ElicitationIntermediate<R> implements ElicitationResult<R> {
    private final R value;
    private final Elicitation<?, R> nextElicitation;

    public ElicitationIntermediate(R value, Elicitation<?, R> nextElicitation) {
        this.value = value;
        this.nextElicitation = nextElicitation;
    }

    @Override
    public R getValue() {
        return value;
    }

    @Override
    public boolean isFinal() {
        return false;
    }

    public Elicitation<?, R> getNextElicitation() {
        return nextElicitation;
    }
}

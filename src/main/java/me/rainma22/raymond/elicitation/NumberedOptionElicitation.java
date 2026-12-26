package me.rainma22.raymond.elicitation;

import java.util.List;
import java.util.function.Supplier;

/**
 * An {@link Elicitation} representing a 0-indexed list of selectable options.
 *
 * @param <R> value type carried by the returned {@link ElicitationResult}
 */
public class NumberedOptionElicitation<R> extends Elicitation<Integer, R> {
    private final List<Supplier<ElicitationResult<R>>> options;

    /**
     * @param options ordered option callbacks; treated as an empty list if {@code null}
     */
    public NumberedOptionElicitation(List<Supplier<ElicitationResult<R>>> options) {
        this.options = options != null ? List.copyOf(options) : List.of();
    }

    /** Returns an immutable view of the option callbacks. */
    public List<Supplier<ElicitationResult<R>>> getOptions() {
        return options;
    }

    /**
     * Invokes the callback at {@code index}, returning {@code null} if that callback is {@code null}.
     *
     * @throws IndexOutOfBoundsException if {@code index} is negative or {@code >= options.size()}
     */
    public ElicitationResult<R> select(int index) {
        if (index < 0 || index >= options.size()) {
            throw new IndexOutOfBoundsException(
                    "Option index " + index + " out of bounds for " + options.size() + " options");
        }
        Supplier<ElicitationResult<R>> callback = options.get(index);
        return callback != null ? callback.get() : null;
    }

    /**
     * Dispatches to {@link #select(int)}, returning {@code null} if {@code index} is {@code null}.
     */
    @Override
    public ElicitationResult<R> apply(Integer index) {
        if (index == null) {
            return null;
        }
        return select(index);
    }

    @Override
    public <V> V accept(ElicitationVisitor<R, V> visitor) {
        return visitor.visit(this);
    }
}

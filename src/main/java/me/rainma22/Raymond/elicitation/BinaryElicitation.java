package me.rainma22.Raymond.elicitation;

import java.util.function.Supplier;

/**
 * An {@link Elicitation} representing a yes/no choice backed by {@link Boolean}.
 *
 * @param <R> value type carried by the returned {@link ElicitationResult}
 */
public class BinaryElicitation<R> extends Elicitation<Boolean, R> {
    private final Supplier<ElicitationResult<R>> yesCallback;
    private final Supplier<ElicitationResult<R>> noCallback;

    /**
     * @param yesCallback callback invoked when {@code true} is selected; may be {@code null}
     * @param noCallback  callback invoked when {@code false} is selected; may be {@code null}
     */
    public BinaryElicitation(
            Supplier<ElicitationResult<R>> yesCallback,
            Supplier<ElicitationResult<R>> noCallback) {
        this.yesCallback = yesCallback;
        this.noCallback = noCallback;
    }

    public Supplier<ElicitationResult<R>> getYesCallback() {
        return yesCallback;
    }

    public Supplier<ElicitationResult<R>> getNoCallback() {
        return noCallback;
    }

    /** Invokes the {@code yes} callback, or returns {@code null} if unset. */
    public ElicitationResult<R> yes() {
        return yesCallback != null ? yesCallback.get() : null;
    }

    /** Invokes the {@code no} callback, or returns {@code null} if unset. */
    public ElicitationResult<R> no() {
        return noCallback != null ? noCallback.get() : null;
    }

    /**
     * Dispatches to {@link #yes()} or {@link #no()}, returning {@code null} if {@code choice} is {@code null}.
     */
    @Override
    public ElicitationResult<R> apply(Boolean choice) {
        if (choice == null) {
            return null;
        }
        return choice ? yes() : no();
    }

    @Override
    public <V> V accept(ElicitationVisitor<R, V> visitor) {
        return visitor.visit(this);
    }
}

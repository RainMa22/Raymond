package me.rainma22.raymond.elicitation;

import java.util.List;
import java.util.function.Supplier;

/**
 * A {@link NumberedOptionElicitation} with optional previous-page and next-page navigation callbacks.
 * Internally, {@code options.size()} represents the previous page and {@code options.size() + 1}
 * represents the next page.
 *
 * @param <R> value type carried by the returned {@link ElicitationResult}
 */
public class PagedNumberedOptionElicitation<R> extends NumberedOptionElicitation<R> {
    private final Supplier<ElicitationResult<R>> previousPageCallback;
    private final Supplier<ElicitationResult<R>> nextPageCallback;

    /**
     * @param options              ordered option callbacks for the current page
     * @param previousPageCallback callback invoked for the previous page; may be {@code null}
     * @param nextPageCallback     callback invoked for the next page; may be {@code null}
     */
    public PagedNumberedOptionElicitation(
            List<Supplier<ElicitationResult<R>>> options,
            Supplier<ElicitationResult<R>> previousPageCallback,
            Supplier<ElicitationResult<R>> nextPageCallback) {
        super(options);
        this.previousPageCallback = previousPageCallback;
        this.nextPageCallback = nextPageCallback;
    }

    public Supplier<ElicitationResult<R>> getPreviousPageCallback() {
        return previousPageCallback;
    }

    public Supplier<ElicitationResult<R>> getNextPageCallback() {
        return nextPageCallback;
    }

    /** Returns the reserved index ({@code options.size()}) mapped to the previous-page callback. */
    public int getPreviousPageIndex() {
        return getOptions().size();
    }

    /** Returns the reserved index ({@code options.size() + 1}) mapped to the next-page callback. */
    public int getNextPageIndex() {
        return getOptions().size() + 1;
    }

    /** Invokes the previous-page callback, or returns {@code null} if unset. */
    public ElicitationResult<R> previousPage() {
        return previousPageCallback != null ? previousPageCallback.get() : null;
    }

    /** Invokes the next-page callback, or returns {@code null} if unset. */
    public ElicitationResult<R> nextPage() {
        return nextPageCallback != null ? nextPageCallback.get() : null;
    }

    /**
     * Dispatches to {@link #previousPage()} or {@link #nextPage()} for the two reserved indices,
     * otherwise delegates to {@link NumberedOptionElicitation#select(int)}.
     */
    @Override
    public ElicitationResult<R> select(int index) {
        if (index == getPreviousPageIndex()) {
            return previousPage();
        }
        if (index == getNextPageIndex()) {
            return nextPage();
        }
        return super.select(index);
    }

    @Override
    public <V> V accept(ElicitationVisitor<R, V> visitor) {
        return visitor.visit(this);
    }
}

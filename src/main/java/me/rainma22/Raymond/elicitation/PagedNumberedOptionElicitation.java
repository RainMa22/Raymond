package me.rainma22.Raymond.elicitation;

import java.util.List;
import java.util.function.Supplier;

/**
 * A {@link NumberedOptionElicitation} with optional previous-page and next-page navigation callbacks.
 * Internally, {@code options.size()} represents the previous page and {@code options.size() + 1}
 * represents the next page.
 *
 * @param <R> result type produced by the selected option or navigation callback
 */
public class PagedNumberedOptionElicitation<R> extends NumberedOptionElicitation<R> {
    private final Supplier<R> previousPageCallback;
    private final Supplier<R> nextPageCallback;

    /**
     * @param options              ordered option callbacks for the current page
     * @param previousPageCallback callback invoked for the previous page; may be {@code null}
     * @param nextPageCallback     callback invoked for the next page; may be {@code null}
     */
    public PagedNumberedOptionElicitation(
            List<Supplier<R>> options,
            Supplier<R> previousPageCallback,
            Supplier<R> nextPageCallback) {
        super(options);
        this.previousPageCallback = previousPageCallback;
        this.nextPageCallback = nextPageCallback;
    }

    public Supplier<R> getPreviousPageCallback() {
        return previousPageCallback;
    }

    public Supplier<R> getNextPageCallback() {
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
    public R previousPage() {
        return previousPageCallback != null ? previousPageCallback.get() : null;
    }

    /** Invokes the next-page callback, or returns {@code null} if unset. */
    public R nextPage() {
        return nextPageCallback != null ? nextPageCallback.get() : null;
    }

    /**
     * Dispatches to {@link #previousPage()} or {@link #nextPage()} for the two reserved indices,
     * otherwise delegates to {@link NumberedOptionElicitation#select(int)}.
     */
    @Override
    public R select(int index) {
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

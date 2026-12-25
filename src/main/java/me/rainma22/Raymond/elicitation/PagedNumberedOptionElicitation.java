package me.rainma22.Raymond.elicitation;

import java.util.List;
import java.util.function.Consumer;

public class PagedNumberedOptionElicitation<T> extends NumberedOptionElicitation<T> {
    private final Consumer<T> previousPageCallback;
    private final Consumer<T> nextPageCallback;

    public PagedNumberedOptionElicitation(
            List<Consumer<T>> currentOptions,
            Consumer<T> previousPageCallback,
            Consumer<T> nextPageCallback) {
        super(currentOptions);
        this.previousPageCallback = previousPageCallback;
        this.nextPageCallback = nextPageCallback;
    }

    public Consumer<T> getPreviousPageCallback() {
        return previousPageCallback;
    }

    public Consumer<T> getNextPageCallback() {
        return nextPageCallback;
    }

    public void previousPage(T context) {
        if (previousPageCallback != null) {
            previousPageCallback.accept(context);
        }
    }

    public void nextPage(T context) {
        if (nextPageCallback != null) {
            nextPageCallback.accept(context);
        }
    }
}

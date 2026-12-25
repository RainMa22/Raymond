package me.rainma22.Raymond.elicitation;

import java.util.List;
import java.util.function.Consumer;

public class NumberedOptionElicitation<T> extends Elicitation<T> {
    private final List<Consumer<T>> options;

    public NumberedOptionElicitation(List<Consumer<T>> options) {
        this.options = options != null ? List.copyOf(options) : List.of();
    }

    public List<Consumer<T>> getOptions() {
        return options;
    }

    public void select(int index, T context) {
        if (index < 0 || index >= options.size()) {
            throw new IndexOutOfBoundsException(
                    "Option index " + index + " out of bounds for " + options.size() + " options");
        }
        Consumer<T> callback = options.get(index);
        if (callback != null) {
            callback.accept(context);
        }
    }
}

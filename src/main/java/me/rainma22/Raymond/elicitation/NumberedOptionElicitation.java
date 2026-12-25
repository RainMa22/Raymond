package me.rainma22.Raymond.elicitation;

import java.util.List;
import java.util.function.Supplier;

public class NumberedOptionElicitation<R> extends Elicitation<Integer, R> {
    private final List<Supplier<R>> options;

    public NumberedOptionElicitation(List<Supplier<R>> options) {
        this.options = options != null ? List.copyOf(options) : List.of();
    }

    public List<Supplier<R>> getOptions() {
        return options;
    }

    public R select(int index) {
        if (index < 0 || index >= options.size()) {
            throw new IndexOutOfBoundsException(
                    "Option index " + index + " out of bounds for " + options.size() + " options");
        }
        Supplier<R> callback = options.get(index);
        return callback != null ? callback.get() : null;
    }

    @Override
    public R apply(Integer index) {
        if (index == null) {
            return null;
        }
        return select(index);
    }
}

package me.rainma22.Raymond.elicitation;

import java.util.function.Supplier;

public class BinaryElicitation<R> extends Elicitation<Boolean, R> {
    private final Supplier<R> yesCallback;
    private final Supplier<R> noCallback;

    public BinaryElicitation(Supplier<R> yesCallback, Supplier<R> noCallback) {
        this.yesCallback = yesCallback;
        this.noCallback = noCallback;
    }

    public Supplier<R> getYesCallback() {
        return yesCallback;
    }

    public Supplier<R> getNoCallback() {
        return noCallback;
    }

    public R yes() {
        return yesCallback != null ? yesCallback.get() : null;
    }

    public R no() {
        return noCallback != null ? noCallback.get() : null;
    }

    @Override
    public R apply(Boolean choice) {
        if (choice == null) {
            return null;
        }
        return choice ? yes() : no();
    }
}

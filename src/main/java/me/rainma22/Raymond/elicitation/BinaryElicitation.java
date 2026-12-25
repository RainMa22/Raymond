package me.rainma22.Raymond.elicitation;

import java.util.function.Consumer;

public class BinaryElicitation<T> extends Elicitation<T> {
    private final Consumer<T> yesCallback;
    private final Consumer<T> noCallback;

    public BinaryElicitation(Consumer<T> yesCallback, Consumer<T> noCallback) {
        this.yesCallback = yesCallback;
        this.noCallback = noCallback;
    }

    public Consumer<T> getYesCallback() {
        return yesCallback;
    }

    public Consumer<T> getNoCallback() {
        return noCallback;
    }

    public void yes(T context) {
        if (yesCallback != null) {
            yesCallback.accept(context);
        }
    }

    public void no(T context) {
        if (noCallback != null) {
            noCallback.accept(context);
        }
    }
}

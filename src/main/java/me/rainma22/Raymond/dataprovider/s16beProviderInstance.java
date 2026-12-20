package me.rainma22.Raymond.dataprovider;

import java.io.IOException;
import java.util.Arrays;

public abstract class s16beProviderInstance extends ProviderInstance {
    protected s16beProviderInstance() {
        super(false);
    }

    @Override
    public byte[] provide(int length) throws IOException {
        byte[] out = inputStream.readNBytes(length);
        if (out.length == length || out.length == 0) {
            return out;
        }
        return Arrays.copyOf(out, length);
    }
}

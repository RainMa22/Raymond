package me.rainma22.Raymond.dataprovider;

import java.io.IOException;
import java.io.InputStream;

public abstract class ProviderInstance {
    public static final int FRAMES_PER_SECOND = 50;
    public final boolean isOpus;
    protected InputStream inputStream = InputStream.nullInputStream();

    protected ProviderInstance(boolean isOpus) {
        this.isOpus = isOpus;
    }

    public abstract byte[] provide(int length) throws IOException;

    public abstract void seek(float second);

    public abstract void setVolume(float volume);

    public void cleanup() {
        try {
            inputStream.close();
        } catch (IOException ex) {
        }
        inputStream = InputStream.nullInputStream();
    }
}

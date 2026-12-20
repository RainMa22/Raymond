package me.rainma22.Raymond.dataprovider;

import java.io.IOException;
import java.io.InputStream;

public abstract class ProviderInstance implements Providable, Seekable, VolumeSettable {
    public static final int FRAMES_PER_SECOND = 50;
    public final boolean isOpus;
    protected InputStream inputStream = InputStream.nullInputStream();

    protected ProviderInstance(boolean isOpus) {
        this.isOpus = isOpus;
    }

    @Override
    public abstract byte[] provide(int length) throws IOException;

    @Override
    public abstract void seek(float second);

    @Override
    public abstract void setVolume(float volume);

    public boolean isInterrupted() {
        return false;
    }

    public void cleanup() {
        try {
            inputStream.close();
        } catch (IOException ex) {
        }
        inputStream = InputStream.nullInputStream();
    }
}

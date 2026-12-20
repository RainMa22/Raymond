package me.rainma22.Raymond.dataprovider;

import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import me.rainma22.Raymond.GlobalOptions;

/**
 * Decoupled caching wrapper around any {@link ProviderInstance}.
 */
public class CachedInstance extends ProviderInstance {
    private final int frameSize;
    private final BlockingQueue<byte[]> cacheQueue;
    private final int numRetries;
    private final ProviderInstance instance;
    private final LoaderThread loader;
    private float volume = 1f;
    private int currFrame = 0;

    public CachedInstance(ProviderInstance instance, int frameSize) {
        this(instance, frameSize, 0f);
    }

    public CachedInstance(ProviderInstance instance, int frameSize, float startSecond) {
        super(instance.isOpus);
        if (instance == null) {
            throw new IllegalArgumentException("instance must not be null");
        }
        this.instance = instance;
        this.frameSize = frameSize;
        int cacheSize = GlobalOptions.getGlobalOptions().getCacheSize();
        this.numRetries = GlobalOptions.getGlobalOptions().getNumRetries();
        this.cacheQueue = (cacheSize <= 0)
                ? new LinkedBlockingDeque<>()
                : new ArrayBlockingQueue<>(cacheSize);
        this.loader = new LoaderThread();
        if (startSecond != 0f) {
            seek(startSecond);
        }
        this.loader.start();
    }

    @Override
    public byte[] provide(int length) throws IOException {
        if (!isOpus && frameSize != length) {
            throw new IOException(String.format("%d != %d !!!", frameSize, length));
        }
        while (!loader.isDone.get() && cacheQueue.isEmpty()) {
            synchronized (loader) {
                loader.notify();
            }
        }
        byte[] out = cacheQueue.poll();
        if (out == null || out.length == 0) {
            return new byte[0];
        }
        currFrame++;
        return out;
    }

    @Override
    public void seek(float second) {
        currFrame = Math.round(second * FRAMES_PER_SECOND);
        synchronized (loader) {
            cacheQueue.clear();
            loader.setCurrFrame(currFrame);
            loader.isDone.set(false);
        }
    }

    @Override
    public void setVolume(float volume) {
        this.volume = volume;
        seek((float) currFrame / FRAMES_PER_SECOND);
    }

    @Override
    public void cleanup() {
        loader.shouldExit.set(true);
        synchronized (loader) {
            loader.notifyAll();
        }
        instance.cleanup();
        super.cleanup();
    }

    private final class LoaderThread extends Thread {
        private static final int WAIT_TIME_MS = 20;
        final AtomicBoolean isDone = new AtomicBoolean(false);
        final AtomicBoolean shouldExit = new AtomicBoolean(false);
        final AtomicInteger currFrame = new AtomicInteger(0);
        private int retries = 0;

        LoaderThread() {
            setName("Loader Thread For " + instance.getClass().getSimpleName());
        }

        void setCurrFrame(int frame) {
            this.currFrame.set(frame);
            instance.seek((float) frame / FRAMES_PER_SECOND);
            instance.setVolume(volume);
            retries = 0;
        }

        private void waitBeforeRetry() {
            try {
                synchronized (this) {
                    wait(WAIT_TIME_MS);
                }
            } catch (InterruptedException e) {
                // ignored
            }
        }

        @Override
        public void run() {
            while (!shouldExit.get()) {
                if (isDone.get()) {
                    waitBeforeRetry();
                    continue;
                }
                synchronized (this) {
                    try {
                        byte[] out = instance.provide(frameSize);
                        if (out.length == 0) {
                            if (instance.isInterrupted()) {
                                throw new IOException("provider is interrupted");
                            }
                            isDone.set(true);
                            continue;
                        }
                        while (!shouldExit.get() && !cacheQueue.offer(out)) {
                            waitBeforeRetry();
                        }
                        currFrame.incrementAndGet();
                    } catch (IOException e) {
                        if (retries > numRetries) {
                            isDone.set(true);
                            continue;
                        }
                        retries++;
                        instance.seek((float) currFrame.get() / FRAMES_PER_SECOND);
                    }
                }
            }
        }
    }
}

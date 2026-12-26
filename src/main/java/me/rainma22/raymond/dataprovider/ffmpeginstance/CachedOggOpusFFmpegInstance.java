package me.rainma22.raymond.dataprovider.ffmpeginstance;

import me.rainma22.raymond.dataprovider.CachedInstance;

public class CachedOggOpusFFmpegInstance extends CachedInstance {
    public CachedOggOpusFFmpegInstance(String inPath, int second) {
        this(inPath, 0, second);
    }

    public CachedOggOpusFFmpegInstance(String inPath, int frameSize, int second) {
        super(new OggOpusFFmpegInstance(inPath), frameSize, second);
    }
}

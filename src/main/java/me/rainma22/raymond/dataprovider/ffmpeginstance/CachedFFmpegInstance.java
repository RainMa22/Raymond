package me.rainma22.raymond.dataprovider.ffmpeginstance;

import me.rainma22.raymond.dataprovider.CachedInstance;

public class CachedFFmpegInstance extends CachedInstance {
    public CachedFFmpegInstance(String inPath, int frameSize, int second) {
        super(new FFmpegInstance(inPath), frameSize, second);
    }
}

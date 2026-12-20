package me.rainma22.Raymond.dataprovider.ffmpeginstance;

import me.rainma22.Raymond.dataprovider.CachedInstance;

public class CachedFFmpegInstance extends CachedInstance {
    public CachedFFmpegInstance(String inPath, int frameSize, int second) {
        super(new FFmpegInstance(inPath), frameSize, second);
    }
}

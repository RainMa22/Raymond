package me.rainma22.Raymond.helper;

import java.util.List;

import me.rainma22.Raymond.extraction.Song;

public class SkipCondition {
    public final int skipNSongs;
    public final List<Song> skipSongs;
    public SkipCondition(int skipNSongs, List<Song> skipSongs) {
        this.skipNSongs = skipNSongs;
        this.skipSongs = skipSongs;
    }
}

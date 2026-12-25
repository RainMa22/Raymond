package me.rainma22.Raymond.extraction;

import java.util.StringJoiner;

public class SongOrPlaylist {
    public final Song song;
    public final Playlist playlist;

    public SongOrPlaylist(Song song, Playlist playlist) {
        this.song = song;
        this.playlist = playlist;
    }

    // public static SongOrPlaylist assumedValid(ParsedYTURL parsed) {
        // return new SongOrPlaylist(song, playlist)
    // }

    public String toString() {
        StringJoiner joiner = new StringJoiner(" with ");
        if (song != null)
            joiner.add("Song: " + song);
        if (playlist != null)
            joiner.add("Playlist: " + playlist);
        return joiner.toString();
    }
}

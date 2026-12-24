package me.rainma22.Raymond.extraction;

public class ParsedYTURL {

    private String video_id = null;
    private String playlist_id = null;
    private int seekSeconds = 0;

    public ParsedYTURL(String video_id, String playlist_id) {
        this(video_id, playlist_id, 0);
    }

    public ParsedYTURL(String video_id, String playlist_id, int seekSeconds) {
        setVideo_id(video_id);
        setPlaylist_id(playlist_id);
        setSeekSeconds(seekSeconds);
    }

    public String getVideo_id() {
        return video_id;
    }

    public void setVideo_id(String video_url) {
        this.video_id = video_url;
    }

    public boolean hasVideo() {
        return video_id != null;
    }

    public String getPlaylist_id() {
        return playlist_id;
    }

    public void setPlaylist_id(String playlist_url) {
        this.playlist_id = playlist_url;
    }

    public boolean hasPlayList() {
        return playlist_id != null;
    }

    public int getSeekSeconds() {
        return seekSeconds;
    }

    public void setSeekSeconds(int seekSeconds) {
        this.seekSeconds = seekSeconds;
    }

}

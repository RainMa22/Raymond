package me.rainma22.raymond.options;

/**
 * CachingOptions
 */
public class CachingOptions {
    private int messageReactions = 32;
    private int buttonCallbacks = 128;
    private int playlistPaginations = 64;
    private int downloaderCache = 16;

    public CachingOptions(){}

    public int getMessageReactions() {
        return messageReactions;
    }

    public void setMessageReactions(int messageReactions) {
        this.messageReactions = messageReactions;
    }

    public int getButtonCallbacks() {
        return buttonCallbacks;
    }

    public void setButtonCallbacks(int buttonCallbacks) {
        this.buttonCallbacks = buttonCallbacks;
    }

    public int getPlaylistPaginations() {
        return playlistPaginations;
    }

    public void setPlaylistPaginations(int playlistPaginations) {
        this.playlistPaginations = playlistPaginations;
    }

    public int getDownloaderCache() {
        return downloaderCache;
    }

    public void setDownloaderCache(int downloaderCache) {
        this.downloaderCache = downloaderCache;
    }

    
}

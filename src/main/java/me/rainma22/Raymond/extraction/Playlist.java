package me.rainma22.Raymond.extraction;

import java.net.URL;

public record Playlist(String name, URL url) {
    public String toString(){
        return String.format("[%s](%s)", name, url); 
    }
}

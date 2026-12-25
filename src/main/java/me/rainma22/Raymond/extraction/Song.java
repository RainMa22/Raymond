package me.rainma22.Raymond.extraction;

import java.net.URL;

public record Song(String name, URL url) {
    public String toString(){
        return String.format("[%s](%s)", name, url); 
    }
}

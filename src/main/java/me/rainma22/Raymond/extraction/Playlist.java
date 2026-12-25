package me.rainma22.Raymond.extraction;

import java.net.URL;
import java.util.Objects;

public class Playlist {
    private final String name;
    private final URL url;

    public Playlist(String name, URL url) {
        this.name = name;
        this.url = url;
    }

    public String name() {
        return name;
    }

    public URL url() {
        return url;
    }

    @Override
    public String toString() {
        return String.format("[%s](%s)", name, url);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Playlist other)) return false;
        return Objects.equals(name, other.name) && Objects.equals(url, other.url);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, url);
    }
}

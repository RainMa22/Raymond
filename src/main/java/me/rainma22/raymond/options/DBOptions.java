package me.rainma22.raymond.options;

import org.json.JSONPropertyName;

public class DBOptions {
    private String url = "jdbc:h2:mem:test_db";
    private int nConnections = 1;

    public DBOptions() {
    }

    @JSONPropertyName("url")
    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    @JSONPropertyName("nConnections")
    public int getNConnections() {
        return nConnections;
    }

    public void setNConnections(int nConnections) {
        this.nConnections = nConnections;
    }
}


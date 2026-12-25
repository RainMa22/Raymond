package me.rainma22.Raymond.extraction;

import java.net.URL;

public class YTURLUtils {

    public static boolean sameVideo(URL arg0, URL arg1) {
        if (arg0.equals(arg1))
            return true;
        var parsed0 = YTURLParser.parseYTURL(arg0);
        var parsed1 = YTURLParser.parseYTURL(arg1);
        if (parsed0.isEmpty() && parsed1.isEmpty()) {
            return true;
        } else if (parsed0.isEmpty() || parsed1.isEmpty()) {
            return false;
        } else if (parsed0.get().getVideo_id().equals(parsed1.get().getVideo_id()))
            return true;
        else {
            return false;
        }
    }
    public static boolean samePlaylist(URL arg0, URL arg1) {
        if (arg0.equals(arg1))
            return true;
        var parsed0 = YTURLParser.parseYTURL(arg0);
        var parsed1 = YTURLParser.parseYTURL(arg1);
        if (parsed0.isEmpty() && parsed1.isEmpty()) {
            return true;
        } else if (parsed0.isEmpty() || parsed1.isEmpty()) {
            return false;
        } else if (parsed0.get().getPlaylist_id().equals(parsed1.get().getPlaylist_id()))
            return true;
        else {
            return false;
        }
    }
    public static boolean same(URL arg0, URL arg1){
        return sameVideo(arg0, arg1) && samePlaylist(arg0, arg1);
    }
}

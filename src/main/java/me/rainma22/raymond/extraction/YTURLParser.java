package me.rainma22.raymond.extraction;

import static me.rainma22.raymond.utils.YTCommon.*;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.ArrayUtils;

import me.rainma22.raymond.debug.Debugger;

public class YTURLParser {
    private static final Debugger debug = Debugger.getInstance();

    private static int asIntDefault0(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            // debug.warn("Exception when parsing '" + s + "' as int': " + e);
            return 0;
        }
    }

    // parse the given url as an Youtube URL, does not check if the underlying
    // video_id/playlist_id is valid
    public static Optional<ParsedYTURL> parseYTURL(URL url) {
        URI uri;
        try {
            uri = url.toURI();
        } catch (URISyntaxException e) {
            debug.warn("Bad URI: " + url.toString() + e.toString());
            e.printStackTrace();
            return Optional.empty();
        }
        String query = uri.getRawQuery();
        Map<String, String> queries = new HashMap<>();
        for (String entry : query.split("\\&")) {
            String[] kvPair = entry.split("=");
            String k = kvPair[0];
            String v = "";
            if (kvPair.length > 1) {
                v = String.join("=", ArrayUtils.subarray(kvPair, 1, kvPair.length));
            }
            v = URLDecoder.decode(v, StandardCharsets.UTF_8);
            queries.put(k, v);
        }
        String video_id = null;
        int seekSeconds = asIntDefault0(queries.get("t"));
        String playlist_id = queries.get("list");

        if (url.toString().startsWith(YOUTUBE_VIDEO_SHORTURL)) {
            video_id = uri.getPath();
        } else if (url.toString().startsWith(YOUTUBE_VIDEO_URL)) {
            video_id = queries.get("v");
        } else if (url.toString().startsWith(YOUTUBE_PLAYLIST_URL)) {
            video_id = null;
        }
        return Optional.of(new ParsedYTURL(video_id, playlist_id, seekSeconds));
    }

}

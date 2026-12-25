package me.rainma22.Raymond.extraction;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor;
import org.schabi.newpipe.extractor.stream.ContentAvailability;

import net.dv8tion.jda.api.exceptions.ParsingException;

import static me.rainma22.Raymond.Utils.YTCommon.*;
import static org.schabi.newpipe.extractor.stream.StreamExtractor.Privacy.*;

public class YTURLValidator {

    public static List<String> checkVideoValidity(String video_id) {
        try {
            List<String> issues = new ArrayList<>();
            var service = NewPipe.getService("YouTube");
            YoutubeStreamExtractor extractor = (YoutubeStreamExtractor) service.getStreamExtractor(
                    YOUTUBE_VIDEO_URL + video_id);
            extractor.fetchPage();
            if (extractor.getAgeLimit() != YoutubeStreamExtractor.NO_AGE_LIMIT)
                issues.add("video is age-restricted");
            if (extractor.getPrivacy().equals(PRIVATE))
                issues.add("video is private");
            if (extractor.getContentAvailability().equals(ContentAvailability.MEMBERSHIP))
                issues.add("Membership only content");
            else if (extractor.getContentAvailability().equals(ContentAvailability.PAID))
                issues.add("Paid content");
            else if (extractor.getContentAvailability().equals(ContentAvailability.UPCOMING))
                issues.add("Upcoming content");
            // else if
            // (extractor.getContentAvailability().equals(ContentAvailability.UNKNOWN))
            // issues.add("Unknown content");

            if (extractor.getAudioStreams().isEmpty() && extractor.getVideoStreams().isEmpty())
                issues.add("no valid stream exists");
            return issues;
        } catch (IOException | ExtractionException | ParsingException e) {
            // ByteArrayOutputStream bos = new ByteArrayOutputStream();
            // PrintStream ps = new PrintStream(bos);
            // e.printStackTrace(ps);
            // ps.close();
            // return List.of(new String(bos.toByteArray(), StandardCharsets.UTF_8));
            return List.of(e.toString() + e.getMessage());
        }
    }

    public static List<String> checkPlaylistValidity(String playlist_id) {
        try {
            List<String> issues = new ArrayList<>();
            var service = NewPipe.getService("YouTube");
            var extractor = service.getPlaylistExtractor(
                    YOUTUBE_PLAYLIST_URL + playlist_id);
            // if
            // (extractor.getContentAvailability().equals(ContentAvailability.MEMBERSHIP))
            // issues.add("Membership only content");
            // else if (extractor.getContentAvailability().equals(ContentAvailability.PAID))
            // issues.add("Paid content");
            // else if
            // (extractor.getContentAvailability().equals(ContentAvailability.UPCOMING))
            // issues.add("Upcoming content");
            // else if
            // (extractor.getContentAvailability().equals(ContentAvailability.UNKNOWN))
            // issues.add("Unknown content");

            return issues;
        } catch (ExtractionException | ParsingException e) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            PrintStream ps = new PrintStream(bos);
            e.printStackTrace(ps);
            ps.close();
            return List.of(new String(bos.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    public static Optional<Song> getValidatedSong(ParsedYTURL parsed) {
        var service = ServiceList.YouTube;
        if (!checkVideoValidity(parsed.getVideo_id()).isEmpty())
            return Optional.empty();
        try {
            var songUrl = YOUTUBE_VIDEO_URL + parsed.getVideo_id();
            var extractor = service.getStreamExtractor(songUrl);
            extractor.fetchPage();
            return Optional.of(new Song(extractor.getName(), URI.create(songUrl).toURL()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public static Optional<Playlist> getValidatedPlaylist(ParsedYTURL parsed) {
        var service = ServiceList.YouTube;
        if (!checkPlaylistValidity(parsed.getPlaylist_id()).isEmpty())
            return Optional.empty();
        try {
            var playlistUrl = YOUTUBE_PLAYLIST_URL + parsed.getPlaylist_id();
            var extractor = service.getPlaylistExtractor(playlistUrl);
            extractor.fetchPage();
            return Optional.of(new Playlist(extractor.getName(), URI.create(playlistUrl).toURL()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public static Optional<SongOrPlaylist> getValidated(ParsedYTURL parsed) {
        var song = getValidatedSong(parsed);
        var playlist = getValidatedPlaylist(parsed);
        if (song.isEmpty() && playlist.isEmpty())
            return Optional.empty();
        return Optional.of(new SongOrPlaylist(song.orElse(null), playlist.orElse(null)));
    }
}
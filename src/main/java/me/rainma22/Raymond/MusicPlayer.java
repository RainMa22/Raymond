package me.rainma22.Raymond;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.StringJoiner;

import org.schabi.newpipe.extractor.ListExtractor.InfoItemsPage;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubePlaylistExtractor;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

import me.rainma22.Raymond.Debug.Debugger;
import me.rainma22.Raymond.Utils.Emojis;
import me.rainma22.Raymond.Utils.TimeStampUtils;
import me.rainma22.Raymond.Utils.YTCommon;
import me.rainma22.Raymond.commands.CommandExecutor;
import me.rainma22.Raymond.extraction.ParsedYTURL;
import me.rainma22.Raymond.extraction.Playlist;
import me.rainma22.Raymond.extraction.Song;
import me.rainma22.Raymond.extraction.YTURLUtils;
import me.rainma22.Raymond.extraction.YTURLParser;
import me.rainma22.Raymond.extraction.YTURLValidator;
import me.rainma22.Raymond.helper.MemberPlaylist;
import me.rainma22.Raymond.helper.SkipCondition;
import me.rainma22.Raymond.options.GuildOptions;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.exceptions.PermissionException;
import net.dv8tion.jda.api.managers.AudioManager;

public class MusicPlayer {
    private static final Debugger debug = Debugger.getInstance();
    public static final int VOLUME_MAX = 150;
    private static final String VOLUME_SET_MSG = "Volume Set to %.2f%%";
    public static final String VOLUME_OUT_OF_RANGE_ERR = "Desired Volume not in valid range!";
    private static final String NO_MUSIC_PLAYING_ERR = "No Music is Playing!";
    private final CommandExecutor commandExecutor;
    private final GuildOptions guildOptions;

    public MusicPlayer(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
        this.guildOptions = GuildOptions.getGuildOptions();
    }

    public String play(Guild guild, Member member, TextChannel msgChannel, String rawUrl) {
        URL url;
        try {
            url = new URI(rawUrl).toURL();
        } catch (MalformedURLException | URISyntaxException e) {
            return "not a valid Url: " + rawUrl;
        }

        var parsed = YTURLParser.parseYTURL(url).orElse(null);
        if (parsed == null) {
            return "Not not a valid Youtube URL";
        }
        List<String> warnings;

        if (parsed.hasVideo()) {
            if (!(warnings = YTURLValidator.checkVideoValidity(parsed.getVideo_id())).isEmpty()) {
                var joiner = new StringJoiner("\n - ");
                joiner.add("Cannot load video: " + url + " due to the following issue(s):");
                warnings.forEach(joiner::add);
                return joiner.toString();
            }
            return playVideo(guild, member, msgChannel, parsed);
        } else if (parsed.hasPlayList()) {
            if (!(warnings = YTURLValidator.checkPlaylistValidity(parsed.getPlaylist_id())).isEmpty()) {
                var joiner = new StringJoiner("\n - ");
                joiner.add("Cannot load playlist: " + url + " due to the following issue(s):");
                warnings.forEach(joiner::add);
                return joiner.toString();
            }
            return loadPlaylist(guild, member, msgChannel, parsed);
        } else
            return "the given url does not contain a valid video url";
    }

    private String playSong(Guild guild, Member member, TextChannel msgChannel, Song song)
            throws ExtractionException, IOException {
        QueuedMusicHandler handler = getOrCreateHandler(guild, member, msgChannel);
        if (handler == null) {
            return member.getAsMention() + ": Please be in a VC to do this!";
        }
        int position = handler.queueSong(song);
        String endMessage = "";
        if (position == 0) {
            endMessage += "Song Loaded: Playing " + song + " Now!";
        } else {
            endMessage += "Song Loaded: Added " + song + " to Queue, position #" + position;
        }
        return endMessage;
    }

    private String playVideo(Guild guild, Member member, TextChannel msgChannel, ParsedYTURL parsed) {
        String santizedUrl = YTCommon.YOUTUBE_VIDEO_URL + parsed.getVideo_id() + "&t=" + parsed.getSeekSeconds();
        URL url;
        try {
            url = URI.create(santizedUrl).toURL();
        } catch (MalformedURLException e) {
            return "Failed to create URI from sanitzed URL: " + santizedUrl + " : " + e;
        }
        try {
            var service = NewPipe.getService("YouTube");
            var extractor = (YoutubeStreamExtractor) service.getStreamExtractor(santizedUrl);
            extractor.fetchPage();
            String songName = extractor.getName();
            Song song = new Song(songName, url);
            String endMessage = playSong(guild, member, msgChannel, song);
            if (parsed.hasPlayList()) {
                try {
                    var playlistExtractor = service
                            .getPlaylistExtractor(YTCommon.YOUTUBE_PLAYLIST_URL + parsed.getPlaylist_id());
                    playlistExtractor.fetchPage();
                    URL playListUrl = URI.create(playlistExtractor.getUrl()).toURL();
                    Playlist pl = new Playlist(playlistExtractor.getName(), playListUrl);
                    msgChannel
                            .sendMessage(String.format(
                                    "Playlist detected: %s, please react if you want to add songs from this playlist.",
                                    pl.toString()))
                            .queue(msg -> {
                                msg.addReaction(Emojis.CHECK).queue();
                                msg.addReaction(Emojis.CANCEL).queue();
                                commandExecutor.addReactionCallback(msg.getIdLong(), (event) -> {
                                    String INSUFFICIENT_PERMISSION_STRING = "Insufficent permission when trying to edit reaction poll. Please re-add Raymond for the best experience!";
                                    if (event.getMember().equals(member)) {
                                        if (event.getEmoji().equals(Emojis.CHECK)) {
                                            commandExecutor.addPlaylistPagination(new MemberPlaylist(member, pl),
                                                    new SkipCondition(0, List.of(song)));
                                            var playlistRes = loadPlaylist(guild, member, msgChannel, parsed);
                                            try {
                                                msg.clearReactions().queue();
                                                msg.editMessage(playlistRes).queue();
                                            } catch (PermissionException e) {
                                                msg.reply(String.join("\n\n", playlistRes,
                                                        INSUFFICIENT_PERMISSION_STRING))
                                                        .queue();
                                            }
                                            commandExecutor.removeReactionCallback(msg.getIdLong());
                                        } else if (event.getEmoji().equals(Emojis.CANCEL)) {
                                            String response = "Playlist addition cancelled.";
                                            try {
                                                msg.clearReactions().queue();
                                                msg.editMessage(response).queue();
                                            } catch (PermissionException e) {
                                                msg.reply(String.join("\n\n", response, INSUFFICIENT_PERMISSION_STRING))
                                                        .queue();
                                            }
                                            commandExecutor.removeReactionCallback(msg.getIdLong());
                                        } else {
                                            // Do nothing
                                        }
                                    }
                                });
                            });
                } catch (Exception e) {
                    endMessage = String.join("\n",
                            "\"playlist detected, but we couldn't extract it: \" + e.getMessage()", endMessage);
                }
            }
            return endMessage;
        } catch (ExtractionException e) {
            debug.error("ExtractionException was thrown", e);
            QueuedMusicHandler handler = commandExecutor.getHandler(guild);
            if (handler != null) {
                handler.loadNextSong();
            }
            return "ERROR! Extraction failed\n";
        } catch (IOException e) {
            debug.error("IOException was thrown", e);
            return "ERROR! " + e.getMessage() + "\n";
        }
    }

    private QueuedMusicHandler getOrCreateHandler(Guild guild, Member member, TextChannel msgChannel) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler != null) {
            return handler;
        }
        AudioManager manager = guild.getAudioManager();
        VoiceChannel vc = null;
        for (Channel channel : guild.getChannels()) {
            if (!(channel instanceof AudioChannel))
                continue;
            VoiceChannel channel1 = (VoiceChannel) channel;
            if (channel1.getMembers().contains(member)) {
                vc = channel1;
                break;
            }
        }
        if (vc == null) {
            return null;
        }
        handler = new QueuedMusicHandler(manager, vc, msgChannel);
        handler.setVolume(guildOptions.getVolumeOf(guild));
        commandExecutor.addHandler(guild, handler);
        return handler;
    }

    private String loadPlaylist(Guild guild, Member member, TextChannel msgChannel, ParsedYTURL parsed) {
        QueuedMusicHandler handler = getOrCreateHandler(guild, member, msgChannel);
        if (handler == null) {
            return member.getAsMention() + ": Please be in a VC to do this!";
        }
        int ogSeekItems = 0, seekItems = 0;
        int addItems = 20;
        Playlist pl = null;
        List<Song> skipSongs = List.of();
        try {
            String sanitizedURL = YTCommon.YOUTUBE_PLAYLIST_URL + parsed.getPlaylist_id();
            var service = NewPipe.getService("YouTube");
            var extractor = (YoutubePlaylistExtractor) service.getPlaylistExtractor(sanitizedURL);
            extractor.fetchPage();
            URL plUrl = URI.create(sanitizedURL).toURL();
            pl = new Playlist(extractor.getName(), plUrl);
            MemberPlaylist key = new MemberPlaylist(member, pl);
            SkipCondition skipCondition = commandExecutor.getPlaylistPagination(key);
            if (skipCondition == null) {
                skipCondition = new SkipCondition(0, List.of());
            }
            ogSeekItems = skipCondition.skipNSongs;
            skipSongs = skipCondition.skipSongs != null ? skipCondition.skipSongs : List.of();
            seekItems = ogSeekItems;
            InfoItemsPage<StreamInfoItem> infoPage = extractor.getInitialPage();
            Page page = null;
            do {
                if (page != null) {
                    infoPage = extractor.getPage(page);
                }
                var items = infoPage.getItems().iterator();
                while (items.hasNext()) {
                    var item = items.next();
                    if (seekItems > 0) {
                        seekItems--;
                        continue;
                    } else if (addItems > 0) {
                        URL itemUrl = URI.create(item.getUrl()).toURL();
                        if (skipSongs.stream().anyMatch(s -> YTURLUtils.sameVideo(s.url(), itemUrl))) {
                            ogSeekItems++;
                            continue;
                        }
                        var parsedItem = YTURLParser.parseYTURL(itemUrl).orElseThrow();
                        if (parsedItem.hasPlayList())
                            parsedItem = new ParsedYTURL(parsedItem.getVideo_id(), null);
                        playVideo(guild, member, msgChannel, parsedItem);
                        addItems--;
                    } else
                        break;
                }
            } while ((page = infoPage.getNextPage()) != null && addItems > 0);
            int added = 20 - addItems;
            int totalSkipped = ogSeekItems - seekItems;
            commandExecutor.addPlaylistPagination(key, new SkipCondition(totalSkipped + added, skipSongs));
            return String.format("added %d items after skipping %d items.", added, totalSkipped);
        } catch (ExtractionException e) {
            debug.error("ExtractionException was thrown", e);
        } catch (IOException e) {
            debug.error("IOException was thrown", e);
        }
        return String.format("added %d items after skipping %d items.", 20 - addItems, ogSeekItems - seekItems);

    }

    public String skip(Guild guild) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return "No Song Playing!";
        }
        Song nextSong = handler.loadNextSong();
        if (nextSong == null) {
            return "No More Songs in Queue!";
        } else {
            return "Song Skipped! Now Playing: " + nextSong;
        }
    }

    public String seek(Guild guild, String rawTimestamp) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return NO_MUSIC_PLAYING_ERR;
        }
        float seekTo;
        try {
            seekTo = TimeStampUtils.asSecond(rawTimestamp);
        } catch (NumberFormatException formatException) {
            return "Invalid Timestamp: " + rawTimestamp + "!";
        } catch (DateTimeParseException dtpe) {
            return "Unable to parse duration String: " + rawTimestamp.toUpperCase();
        }
        handler.seekCurrentMusic(seekTo);
        return String.format("Seeking to %s(%.02f Seconds).", rawTimestamp, seekTo);
    }

    public String stop(Guild guild) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return NO_MUSIC_PLAYING_ERR;
        }
        handler.stop();
        commandExecutor.removeHandler(guild);
        return null;
    }

    public String getVolume(Guild guild) {
        int currentVolumePercent = Math.round(guildOptions.getVolumeOf(guild) * 100);
        return "Current Volume is " + currentVolumePercent + "%";
    }

    public String setVolume(Guild guild, float volume) {
        if (volume < 0 || volume > VOLUME_MAX) {
            return VOLUME_OUT_OF_RANGE_ERR;
        }
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return NO_MUSIC_PLAYING_ERR;
        }
        handler.setVolume(volume / 100);
        guildOptions.setVolumeOf(guild, volume / 100);
        try {
            guildOptions.save();
        } catch (IOException ignored) {
            // ...
        }
        return String.format(VOLUME_SET_MSG, volume);
    }

    public String getQueueString(Guild guild) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return "No song is currently playing";
        }
        var songs = List.copyOf(handler.getSongQueue());
        if (songs.isEmpty()) {
            return "No song is currently playing";
        }
        StringJoiner joiner = new StringJoiner("\n - ");
        joiner.add("## Currently in Queue: ");
        for (int i = 0; i < songs.size(); i++) {
            var song = songs.get(i).toString();
            if (i == 0) {
                joiner.add("playing: " + song);
            } else {
                joiner.add(song);
            }
        }
        return joiner.toString();
    }

    public String getCurrentMusicString(Guild guild) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return "No song is currently playing";
        }
        var song = handler.getSongQueue().poll();
        if (song == null) {
            return "No song is currently playing";
        }
        return "Currently playing " + song;
    }

    public boolean hasActiveHandler(Guild guild) {
        return commandExecutor.getHandler(guild) != null;
    }
}

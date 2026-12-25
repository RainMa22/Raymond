package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import me.rainma22.Raymond.Utils.Emojis;
import me.rainma22.Raymond.Utils.YTCommon;
import me.rainma22.Raymond.extraction.ParsedYTURL;
import me.rainma22.Raymond.extraction.Playlist;
import me.rainma22.Raymond.extraction.Song;
import me.rainma22.Raymond.extraction.YTSongURLUtils;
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
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.message.react.MessageReactionAddEvent;
import net.dv8tion.jda.api.exceptions.PermissionException;
import net.dv8tion.jda.api.managers.AudioManager;

import org.apache.commons.collections4.map.LRUMap;
import org.schabi.newpipe.extractor.ListExtractor.InfoItemsPage;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubePlaylistExtractor;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PlayCommand implements iCommand {
    private final Map<Guild, QueuedMusicHandler> handlerMap;
    private final GuildOptions guildOptions;
    private Map<Long, Consumer<MessageReactionAddEvent>> messageReactionMap;
    private LRUMap<MemberPlaylist, SkipCondition> playlistPaginations;

    public PlayCommand(Map<Guild, QueuedMusicHandler> handlerMap) {
        this.handlerMap = handlerMap;
        guildOptions = GuildOptions.getGuildOptions();
    }

    public PlayCommand(Map<Guild, QueuedMusicHandler> handlerMap2,
            LRUMap<Long, Consumer<MessageReactionAddEvent>> messageReactionMap,
            LRUMap<MemberPlaylist, SkipCondition> playlistPaginations) {
        this(handlerMap2);
        this.messageReactionMap = messageReactionMap;
        this.playlistPaginations = playlistPaginations;
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        MessageChannelUnion msgChannel = event.getChannel();
        if (cmds.length < 2) {
            msgChannel.sendMessage(String.join("\n", "No URL found!",
                    getDescription())).queue();
            return;
        }
        String result = play(event.getGuild(), event.getMember(), msgChannel.asTextChannel(), cmds[1]);
        msgChannel.sendMessage(result).queue();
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
            QueuedMusicHandler handler = handlerMap.get(guild);
            if (handler == null) {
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
                    return member.getAsMention() + ": Please be in a VC to do this!";
                }
                handler = new QueuedMusicHandler(manager, vc, msgChannel);
                handler.setVolume(guildOptions.getVolumeOf(guild));
            }
            handlerMap.put(guild, handler);
            int position = handler.queueSong(song);
            String endMessage = "";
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
                                messageReactionMap.put(msg.getIdLong(), (event) -> {
                                    if (event.getMember().equals(member)) {
                                        if (event.getEmoji().equals(Emojis.CHECK)) {
                                            playlistPaginations.put(new MemberPlaylist(member, pl),
                                                    new SkipCondition(position, List.of(song)));
                                            var playlistRes = loadPlaylist(guild, member, msgChannel, parsed);
                                            try {
                                                msg.clearReactions().queue();
                                                msg.editMessage(playlistRes).queue();
                                            } catch (PermissionException e) {
                                                msg.reply(String.join("\n\n", playlistRes,
                                                        "Insufficent permission when trying to edit the reaction poll. Please re-add Raymond for the best experience!"))
                                                        .queue();
                                            }
                                            messageReactionMap.remove(msg.getIdLong());
                                        } else if (event.getEmoji().equals(Emojis.CANCEL)) {
                                            try {
                                                msg.clearReactions().queue();
                                                msg.editMessage("Playlist addition Cancelled.").queue();
                                            } catch (PermissionException e) {
                                                msg.reply(
                                                        "Insufficent permission when trying to edit reaction poll. Please re-add Raymond for the best experience!")
                                                        .queue();
                                            }
                                            messageReactionMap.remove(msg.getIdLong());
                                        } else {
                                            // Do nothing
                                        }
                                    }
                                });
                            });
                } catch (Exception e) {
                    endMessage = "playlist detected, but we couldn't extract it: " + e.getMessage();
                }
            }
            if (position == 0) {
                endMessage += "Song Loaded: Playing " + song + " Now!";
            } else {
                endMessage += "Song Loaded: Added " + song + " to Queue, position #" + position;
            }
            return endMessage;
        } catch (ExtractionException e) {
            Logger.getAnonymousLogger().log(Level.SEVERE, "ExtractionException was thrown", e);
            QueuedMusicHandler handler = handlerMap.get(guild);
            if (handler != null) {
                handler.loadNextSong();
            }
            return "ERROR! Extraction failed\n";
        } catch (IOException e) {
            Logger.getAnonymousLogger().log(Level.SEVERE, "IOException was thrown", e);
            return "ERROR! " + e.getMessage() + "\n";
        }
    }

    private String loadPlaylist(Guild guild, Member member, TextChannel msgChannel, ParsedYTURL parsed) {
        QueuedMusicHandler handler = handlerMap.get(guild);
        if (handler == null) {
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
                return member.getAsMention() + ": Please be in a VC to do this!";
            }
            handler = new QueuedMusicHandler(manager, vc, msgChannel);
            handler.setVolume(guildOptions.getVolumeOf(guild));
        }
        int ogSeekItems = 0, seekItems = 0;
        int addItems = 20;
        try {
            String sanitizedURL = YTCommon.YOUTUBE_PLAYLIST_URL + parsed.getPlaylist_id();
            var service = NewPipe.getService("YouTube");
            var extractor = (YoutubePlaylistExtractor) service.getPlaylistExtractor(sanitizedURL);
            extractor.fetchPage();
            URL plUrl = URI.create(sanitizedURL).toURL();
            Playlist pl = new Playlist(extractor.getName(), plUrl);
            SkipCondition skipCondition = playlistPaginations.getOrDefault(
                    new MemberPlaylist(member, pl), new SkipCondition(0, List.of()));
            ogSeekItems = skipCondition.skipNSongs;
            List<Song> skipSongs = skipCondition.skipSongs != null ? skipCondition.skipSongs : List.of();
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
                        if (skipSongs.stream().anyMatch(s -> YTSongURLUtils.sameVideo(s.url(), itemUrl))) {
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
        } catch (ExtractionException e) {
            Logger.getAnonymousLogger().log(Level.SEVERE, "ExtractionException was thrown", e);
        } catch (IOException e) {
            Logger.getAnonymousLogger().log(Level.SEVERE, "IOException was thrown", e);
        }
        return String.format("added %d items after skipping %d items.", 20 - addItems, ogSeekItems - seekItems);

    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Plays a YouTube video URL.",
                "- Note: currently supports playlists, **experimentally**.",
                "Usage: `!play [Youtube URL]`");
    }
}

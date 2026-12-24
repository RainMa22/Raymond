package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import me.rainma22.Raymond.options.GuildOptions;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.managers.AudioManager;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PlayCommand implements iCommand {
    private final Map<Guild, QueuedMusicHandler> handlerMap;
    private final GuildOptions guildOptions;

    public PlayCommand(Map<Guild, QueuedMusicHandler> handlerMap) {
        this.handlerMap = handlerMap;
        guildOptions = GuildOptions.getGuildOptions();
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
            return "bad Url: " + rawUrl;
        }

        try {
            QueuedMusicHandler handler = handlerMap.get(guild);
            if (handler == null) {
                AudioManager manager = guild.getAudioManager();
                VoiceChannel vc = null;
                for (Channel channel : guild.getChannels()) {
                    if (!(channel instanceof AudioChannel)) continue;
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
            int position = handler.queueURL(url);
            if (position == 0) {
                return "Song Loaded: Playing Now!";
            } else {
                return "Song Loaded: Added to Queue, position #" + position;
            }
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

    @Override
    public String getDescription(String separator) {
        return String.join(separator,"Plays a YouTube video URL.",
                "- Note: currently does not support playlists.",
                "Usage: `!play [Youtube URL]`");
    }
}

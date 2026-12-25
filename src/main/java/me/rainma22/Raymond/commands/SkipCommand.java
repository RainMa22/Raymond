package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import me.rainma22.Raymond.extraction.Song;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

import java.util.Map;

public class SkipCommand implements iCommand{
    private Map<Guild,QueuedMusicHandler> handlerMap;

    public SkipCommand(Map<Guild, QueuedMusicHandler> handlerMap){
        this.handlerMap = handlerMap;
    }
    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        Guild guild = event.getGuild();
        MessageChannel channel = event.getChannel();

        String result = skip(guild);
        channel.sendMessage(result).queue();
    }

    public String skip(Guild guild) {
        QueuedMusicHandler handler = handlerMap.getOrDefault(guild, null);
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

    @Override
    public String getDescription(String separator) {
        return "Skips the current song.";
    }
}

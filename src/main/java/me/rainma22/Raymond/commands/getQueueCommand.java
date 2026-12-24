package me.rainma22.Raymond.commands;

import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import me.rainma22.Raymond.QueuedMusicHandler;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public class getQueueCommand implements iCommand {
    private final Map<Guild, QueuedMusicHandler> handlerMap;

    public getQueueCommand(Map<Guild, QueuedMusicHandler> handlerMap) {
        this.handlerMap = handlerMap;
    }

    public String getQueueString(Guild guild) {
        QueuedMusicHandler handler = handlerMap.get(guild);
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

    public void accept(MessageReceivedEvent event, String[] cmds) {
        event.getChannel().sendMessage(getQueueString(event.getGuild())).queue();
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Get the current music queue.",
                "Usage: `!queue`");
    }

}
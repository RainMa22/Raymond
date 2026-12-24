package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

import java.util.Map;

public class StopCommand implements iCommand{
    private final Map<Guild, QueuedMusicHandler> handlerMap;

    public StopCommand(Map<Guild,QueuedMusicHandler> handlerMap){
        this.handlerMap = handlerMap;
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        String result = stop(event.getGuild());
        if (result != null) {
            event.getChannel().sendMessage(result).queue();
        }
    }

    public String stop(Guild guild) {
        QueuedMusicHandler handler = handlerMap.getOrDefault(guild, null);
        if (handler == null) {
            return "No Music is Playing!";
        }
        handler.stop();
        handlerMap.remove(guild);
        return null;
    }

    @Override
    public String getDescription(String separator) {
        return "Stops this bot from playing and make it disconnect.";
    }
}

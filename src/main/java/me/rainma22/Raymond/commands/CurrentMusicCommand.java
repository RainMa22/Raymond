package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public class CurrentMusicCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public CurrentMusicCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    public String getCurrentMusicString(Guild guild) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return "No song is currently playing";
        }
        var queue = handler.getSongQueue();
        var song = queue.poll();
        if (song == null) {
            return "No song is currently playing";
        }
        return "Currently playing " + song;
    }

    public void accept(MessageReceivedEvent event, String[] cmds) {
        event.getChannel().sendMessage(getCurrentMusicString(event.getGuild())).queue();
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Get the currently playing music.",
            "Usage: `!playing`"
        );
    }

    
}
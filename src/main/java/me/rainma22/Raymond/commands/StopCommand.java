package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public class StopCommand implements iCommand{
    private final CommandExecutor commandExecutor;

    public StopCommand(CommandExecutor commandExecutor){
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        String result = stop(event.getGuild());
        if (result != null) {
            event.getChannel().sendMessage(result).queue();
        }
    }

    public String stop(Guild guild) {
        QueuedMusicHandler handler = commandExecutor.getHandler(guild);
        if (handler == null) {
            return "No Music is Playing!";
        }
        handler.stop();
        commandExecutor.removeHandler(guild);
        return null;
    }

    @Override
    public String getDescription(String separator) {
        return "Stops this bot from playing and make it disconnect.";
    }
}

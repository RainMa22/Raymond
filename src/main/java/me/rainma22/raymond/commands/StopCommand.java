package me.rainma22.raymond.commands;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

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
        return commandExecutor.getMusicPlayer().stop(guild);
    }

    @Override
    public String getDescription(String separator) {
        return "Stops this bot from playing and make it disconnect.";
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("stop", getDescription("\0").split("\0")[0]);
    }
}

package me.rainma22.Raymond.commands;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class SkipCommand implements iCommand{
    private final CommandExecutor commandExecutor;

    public SkipCommand(CommandExecutor commandExecutor){
        this.commandExecutor = commandExecutor;
    }
    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        Guild guild = event.getGuild();
        MessageChannel channel = event.getChannel();

        String result = skip(guild);
        channel.sendMessage(result).queue();
    }

    public String skip(Guild guild) {
        return commandExecutor.getMusicPlayer().skip(guild);
    }

    @Override
    public String getDescription(String separator) {
        return "Skips the current song.";
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("skip", getDescription("\0").split("\0")[0]);
    }
}

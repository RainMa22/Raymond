package me.rainma22.raymond.commands;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class CurrentMusicCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public CurrentMusicCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    public String getCurrentMusicString(Guild guild) {
        return commandExecutor.getMusicPlayer().getCurrentMusicString(guild);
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

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("playing", getDescription("\0").split("\0")[0]);
    }

    
}
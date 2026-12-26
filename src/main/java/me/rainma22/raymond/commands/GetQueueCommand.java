package me.rainma22.raymond.commands;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class GetQueueCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public GetQueueCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    public String getQueueString(Guild guild) {
        return commandExecutor.getMusicPlayer().getQueueString(guild);
    }

    public void accept(MessageReceivedEvent event, String[] cmds) {
        event.getChannel().sendMessage(getQueueString(event.getGuild()))
                .setSuppressEmbeds(true).queue();
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Get the current music queue.",
                "Usage: `!queue`");
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("queue", getDescription("\0").split("\0")[0]);
    }

}
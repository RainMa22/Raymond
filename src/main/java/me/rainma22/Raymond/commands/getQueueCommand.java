package me.rainma22.Raymond.commands;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public class getQueueCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public getQueueCommand(CommandExecutor commandExecutor) {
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

}
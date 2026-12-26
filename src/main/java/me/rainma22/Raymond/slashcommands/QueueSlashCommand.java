package me.rainma22.Raymond.slashcommands;

import me.rainma22.Raymond.commands.CommandExecutor;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class QueueSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public QueueSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        String response = commandExecutor.getMusicPlayer().getQueueString(event.getGuild());
        event.reply(response).queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("queue", "Get the current music queue.");
    }
}

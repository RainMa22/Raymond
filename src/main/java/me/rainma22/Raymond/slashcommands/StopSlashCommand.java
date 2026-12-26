package me.rainma22.Raymond.slashcommands;

import me.rainma22.Raymond.commands.CommandExecutor;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class StopSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public StopSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        String response = commandExecutor.getMusicPlayer().stop(event.getGuild());
        event.reply(response != null ? response : "Bot stopped and queue cleared.").queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("stop", "Stops this bot from playing and make it disconnect.");
    }
}

package me.rainma22.Raymond.slashcommands;

import me.rainma22.Raymond.commands.CommandExecutor;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class CurrentMusicSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public CurrentMusicSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        String response = commandExecutor.getMusicPlayer().getCurrentMusicString(event.getGuild());
        event.reply(response).queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("playing", "Get the currently playing music.");
    }
}

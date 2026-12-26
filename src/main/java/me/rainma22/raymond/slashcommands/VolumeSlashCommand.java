package me.rainma22.raymond.slashcommands;

import me.rainma22.raymond.commands.CommandExecutor;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class VolumeSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public VolumeSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption("volume");
        String response;
        if (option == null) {
            response = commandExecutor.getMusicPlayer().getVolume(event.getGuild());
        } else {
            response = commandExecutor.getMusicPlayer().setVolume(event.getGuild(), (float) option.getAsDouble());
        }
        event.reply(response).queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("volume", "Sets the volume of the bot.")
                .addOption(OptionType.NUMBER, "volume", "Desired volume percentage (0-150)", false);
    }
}

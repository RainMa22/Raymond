package me.rainma22.Raymond.slashcommands;

import me.rainma22.Raymond.commands.CommandExecutor;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class SeekSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public SeekSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption("timestamp");
        if (option == null || option.getAsString().isBlank()) {
            event.reply("Please enter a timestamp to seek to!").queue();
            return;
        }
        String response = commandExecutor.getMusicPlayer().seek(event.getGuild(), option.getAsString());
        event.reply(response).queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("seek", "Seek to a certain second count.")
                .addOption(OptionType.STRING, "timestamp",
                        "Timestamp in [[hour]H][[minute]M][[second]S] format (ex 1H2M3S for 1 hour 2 minutes and 3 seconds)",
                        true);
    }
}

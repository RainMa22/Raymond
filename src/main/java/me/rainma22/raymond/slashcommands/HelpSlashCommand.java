package me.rainma22.raymond.slashcommands;

import java.util.Map;
import java.util.StringJoiner;

import me.rainma22.raymond.commands.iCommand;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class HelpSlashCommand implements iSlashCommand {
    private final Map<String, iCommand> supportedCommands;

    public HelpSlashCommand(Map<String, iCommand> supportedCommands) {
        this.supportedCommands = supportedCommands;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        StringJoiner joiner = new StringJoiner("\n");
        joiner.add("# List of available commands:");
        for (Map.Entry<String, iCommand> entry : supportedCommands.entrySet()) {
            joiner.add(" ## " + entry.getKey() + ": ");
            joiner.add("\t > " + entry.getValue().getDescription("\n\t > "));
        }
        event.reply(joiner.toString()).queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("help", "Display this help message.");
    }
}

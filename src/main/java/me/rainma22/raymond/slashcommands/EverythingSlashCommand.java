package me.rainma22.raymond.slashcommands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class EverythingSlashCommand implements iSlashCommand {
    @Override
    public void accept(SlashCommandInteractionEvent event) {
        event.reply("https://tenor.com/view/404-not-found-error-20th-century-fox-gif-24907780").queue();
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("everything", "What does this do?");
    }
}

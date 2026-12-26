package me.rainma22.raymond.slashcommands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;

public interface iSlashCommand {
    void accept(SlashCommandInteractionEvent event);

    CommandData asSlashCommand();
}

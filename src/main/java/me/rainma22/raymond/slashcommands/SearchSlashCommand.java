package me.rainma22.raymond.slashcommands;

import me.rainma22.raymond.commands.CommandExecutor;
import me.rainma22.raymond.helper.ToolResponse;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class SearchSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public SearchSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption("query");
        if (option == null || option.getAsString().isBlank()) {
            event.reply("No query provided!").queue();
            return;
        }
        String query = option.getAsString();
        Member member = event.getMember();
        event.deferReply(false).queue(hook -> {
            ToolResponse<Integer> result = commandExecutor.getMusicFinder()
                    .search(event.getGuild(), member, event.getChannel().asTextChannel(), query);
            if (result.hasElicitation()) {
                result.getElicitation().accept(
                        new SlashElicitationVisitor(commandExecutor, hook, member, result.getResponse()));
            } else {
                hook.editOriginal(result.getResponse()).queue();
            }
        });
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("search", "Search for music")
                .addOption(OptionType.STRING, "query", "Search query for music", true);
    }
}

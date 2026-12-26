package me.rainma22.raymond.slashcommands;

import me.rainma22.raymond.commands.CommandExecutor;
import me.rainma22.raymond.helper.ToolResponse;
import me.rainma22.raymond.utils.URIUtils;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class PlaySlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public PlaySlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption("urlOrQuery");
        if (option == null || option.getAsString().isBlank()) {
            event.reply("No URL or query provided!").queue();
            return;
        }
        String input = option.getAsString();
        Member member = event.getMember();
        if (!URIUtils.isAbsoluteURI(input)) {
            event.deferReply(false).queue(hook -> {
                ToolResponse<Integer> result = commandExecutor.getMusicFinder()
                        .search(event.getGuild(), member, event.getChannel().asTextChannel(), input);
                if (result.hasElicitation()) {
                    result.getElicitation().accept(
                            new SlashElicitationVisitor(commandExecutor, hook, member, result.getResponse()));
                } else {
                    hook.editOriginal(result.getResponse()).queue();
                }
            });
            return;
        }
        event.deferReply(false).queue(hook -> {
            ToolResponse<Boolean> result = commandExecutor.getMusicPlayer()
                    .play(event.getGuild(), member, event.getChannel().asTextChannel(), input);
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
        return Commands.slash("play", "Plays a YouTube video URL.")
                .addOption(OptionType.STRING, "url_or_query", "YouTube URL or search query", true);
    }
}

package me.rainma22.raymond.commands;

import org.apache.commons.lang3.ArrayUtils;

import me.rainma22.raymond.helper.ToolResponse;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class SearchCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public SearchCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        if (cmds.length < 2) {
            event.getChannel().sendMessage(String.join("\n", "No query provided!",
                    getDescription())).queue();
            return;
        }
        String query = String.join(" ", ArrayUtils.subarray(cmds, 1, cmds.length));
        Member member = event.getMember();
        ToolResponse<Integer> result = commandExecutor.getMusicFinder()
                .search(event.getGuild(), member, event.getChannel().asTextChannel(), query);
        if (result.hasElicitation()) {
            event.getChannel().sendMessage(result.getResponse()).setSuppressEmbeds(true).queue(msg ->
                    result.getElicitation().accept(new CommandElicitationVisitor(commandExecutor, msg, member)));
        } else {
            event.getChannel().sendMessage(result.getResponse()).setSuppressEmbeds(true).queue();
        }
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Search for music",
                "- Usage: `!search <query>`");
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("search", getDescription("\0").split("\0")[0])
                .addOption(OptionType.STRING, "query", "Search query for music", true);
    }

}

package me.rainma22.Raymond.commands;

import java.util.List;
import java.util.StringJoiner;

import org.apache.commons.lang3.ArrayUtils;

import me.rainma22.Raymond.extraction.SongOrPlaylist;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public class SearchCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public SearchCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    public String search(Guild guild, String query) {
        List<SongOrPlaylist> results = commandExecutor.getMusicFinder().findMusic(guild, query);
        if (results.isEmpty()) {
            return "No results found for: " + query;
        }
        StringJoiner joiner = new StringJoiner("\n");
        joiner.add("## Search results for `" + query + "`:");
        for (int i = 0; i < results.size(); i++) {
            joiner.add((i + 1) + ". " + results.get(i));
        }
        return joiner.toString();
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        if (cmds.length < 2) {
            event.getChannel().sendMessage(String.join("\n", "No query provided!",
                    getDescription())).queue();
            return;
        }
        String query = String.join(" ", ArrayUtils.subarray(cmds, 1, cmds.length));
        String result = search(event.getGuild(), query);
        event.getChannel().sendMessage(result).setSuppressEmbeds(true).queue();
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Search for music",
                "- Usage: `!search <query>`");
    }

}

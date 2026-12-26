package me.rainma22.Raymond.commands;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class SeekCommand implements iCommand {
    private final CommandExecutor commandExecutor;
    private static final String USAGE_STRING = "Usage:`!seek [[hour]H][[minute]M][[second][S]]`";
    public SeekCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        if (cmds.length < 2) {
            event.getMessage().reply(String.join("\n",
                    "Please Enter a timestamp to seek to!",
                    USAGE_STRING)).queue();
        }
        event.getMessage().reply(seek(event.getGuild(), cmds[1])).queue();
    }

    public String seek(Guild guild, String rawTimestamp) {
        return commandExecutor.getMusicPlayer().seek(guild, rawTimestamp);
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Seek to a certain second count.",
                USAGE_STRING);
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("seek", getDescription("\0").split("\0")[0])
                .addOption(OptionType.STRING, "timestamp", "Timestamp in [[hour]H][[minute]M][[second]S] format (ex 1H2M3S for 1 hour 2 minutes and 3 seconds)", true);
    }
}

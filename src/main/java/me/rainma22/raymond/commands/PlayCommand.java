package me.rainma22.raymond.commands;

import me.rainma22.raymond.helper.ToolResponse;
import me.rainma22.raymond.utils.URIUtils;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class PlayCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public PlayCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        MessageChannelUnion msgChannel = event.getChannel();
        if (cmds.length < 2) {
            msgChannel.sendMessage(String.join("\n", "No URL found!",
                    getDescription())).queue();
            return;
        }
        if (!URIUtils.isAbsoluteURI(cmds[1])) {
            new SearchCommand(commandExecutor).accept(event, cmds);
            return;
        }
        Member member = event.getMember();
        ToolResponse<?> result = play(event.getGuild(), member, msgChannel.asTextChannel(), cmds[1]);
        if (result.hasElicitation()) {
            msgChannel.sendMessage(result.getResponse()).queue(
                    msg -> result.getElicitation().accept(new CommandElicitationVisitor(commandExecutor, msg, member)));
        } else {
            msgChannel.sendMessage(result.getResponse()).queue();
        }
    }

    public ToolResponse<Boolean> play(Guild guild, Member member, TextChannel msgChannel, String rawUrl) {
        return commandExecutor.getMusicPlayer().play(guild, member, msgChannel, rawUrl);
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Plays a YouTube video/playlist URL.",
                "Usage: `!play [Youtube URL]`");
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("play", getDescription("\0").split("\0")[0])
                .addOption(OptionType.STRING, "url_or_query", "YouTube URL or search query", true);
    }
}

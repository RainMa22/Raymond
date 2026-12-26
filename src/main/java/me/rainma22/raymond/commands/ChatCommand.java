package me.rainma22.raymond.commands;

import java.text.MessageFormat;

import org.apache.commons.lang3.ArrayUtils;

import me.rainma22.raymond.llm.MemoryChatBot;
import me.rainma22.raymond.llm.MusicToolsChattable;
import me.rainma22.raymond.llm.tools.DiscordTools;
import me.rainma22.raymond.llm.tools.MusicTools;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public final class ChatCommand implements iCommand {
    private final CommandExecutor commandExecutor;

    public ChatCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    public void accept(MessageReceivedEvent event, String[] cmds) {
        String userContent = String.join(" ", ArrayUtils.subarray(cmds, 1, cmds.length));
        handleLLMChat(event, userContent);
    }

    private void handleLLMChat(MessageReceivedEvent event, String userContent) {
        var selfUser = event.getJDA().getSelfUser();
        var guild = event.getGuild();
        var author = event.getAuthor();
        var channel = event.getChannel();
        MusicToolsChattable chatBot = commandExecutor.getChatBot(guild);
        if (chatBot == null) {
            var bot = new MemoryChatBot(guild);
            bot.setMusicTools(
                    new MusicTools(guild, commandExecutor.getMusicPlayer(), commandExecutor.getMusicFinder()));
            bot.setDiscordTools(new DiscordTools(guild));
            chatBot = bot;
            commandExecutor.addChatBot(guild, chatBot);
        }

        var roles = guild.getSelfMember().getRoles();
        String response = "No Response for bot";
        synchronized (chatBot) {
            chatBot.getMusicTools().setContext(author, channel);
            String authorString = MessageFormat.format("({0})", author.getAsMention());
            String content = userContent.replace(selfUser.getAsMention(), "@Raymond")
                    .replace(guild.getRoleByBot(selfUser).getAsMention(), "@Raymond");
            for (var role : roles) {
                content = content.replace(role.getAsMention(), "@Raymond");
            }
            content = String.join(": ", authorString, content);
            response = chatBot.chat(content);
        }
        for (int chars = 0; chars < response.length(); chars += 2000) {
            String chunk = response.substring(chars, Math.min(response.length(), chars + 2000));
            if (chars == 0) {
                event.getMessage().reply(chunk).queue();
            } else {
                event.getChannel().sendMessage(chunk).queue();
            }
        }
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Chat with an LLM",
                "- Usage: `!chat <msg>`",
                "(Note: the server needs to be configured with LLM access to use this command)");
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("chat", getDescription("\0").split("\0")[0])
                .addOption(OptionType.STRING, "message", "message to send to the llm");
    }
}
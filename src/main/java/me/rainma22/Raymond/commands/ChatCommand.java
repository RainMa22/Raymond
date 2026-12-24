package me.rainma22.Raymond.commands;

import java.text.MessageFormat;
import java.util.Map;

import org.apache.commons.lang3.ArrayUtils;

import me.rainma22.Raymond.QueuedMusicHandler;
import me.rainma22.Raymond.llm.MemoryChatBot;
import me.rainma22.Raymond.llm.MusicToolsChattable;
import me.rainma22.Raymond.llm.tools.MusicTools;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public final class ChatCommand implements iCommand {
    private final Map<Guild, QueuedMusicHandler> handlerMap;
    private final Map<Guild, MusicToolsChattable> chatBotMap;

    public ChatCommand(Map<Guild, QueuedMusicHandler> handlerMap, Map<Guild, MusicToolsChattable> chatBotMap) {
        this.handlerMap = handlerMap;
        this.chatBotMap = chatBotMap;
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
        MusicToolsChattable chatBot = chatBotMap.computeIfAbsent(guild,
                (k) -> {
                    var bot = new MemoryChatBot(guild);
                    bot.setMusicTools(new MusicTools(guild, handlerMap));
                    return bot;
                });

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
}
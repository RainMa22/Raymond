package me.rainma22.Raymond;

import me.rainma22.Raymond.commands.*;
import me.rainma22.Raymond.llm.Chattable;
import me.rainma22.Raymond.llm.MemoryChatBot;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.apache.commons.collections4.map.LinkedMap;

import java.text.MessageFormat;
import java.util.HashMap;
import java.util.Map;

public class MusicBot extends ListenerAdapter {
    private Map<String, iCommand> supportedCommands = new LinkedMap<>();
    private Map<Guild, QueuedMusicHandler> handlerMap = new HashMap<>();
    private Map<Guild, Chattable> chatBotMap = new HashMap<>();

    private ChatCommand chatCommand = new ChatCommand(handlerMap, chatBotMap);

    public MusicBot() {
        super();
        supportedCommands.put("!play", new PlayCommand(handlerMap));
        supportedCommands.put("!skip", new SkipCommand(handlerMap));
        supportedCommands.put("!stop", new StopCommand(handlerMap));
        supportedCommands.put("!volume", new VolumeCommand(handlerMap));
        supportedCommands.put("!seek", new SeekCommand(handlerMap));
        supportedCommands.put("!everything", new EverythingCommand());
        supportedCommands.put("!chat", chatCommand);
        supportedCommands.put("!help", new HelpCommand(supportedCommands));
    }

    public void handleLLMChat(MessageReceivedEvent event) {
        String userContent = event.getMessage().getContentRaw();
        var selfUser = event.getJDA().getSelfUser();
        var guild = event.getGuild();
        var author = event.getAuthor();
        var channel = event.getChannel();
        Chattable chatBot = chatBotMap.computeIfAbsent(guild,
                (k) -> new MemoryChatBot(guild));
        chatBotMap.put(guild, chatBot);

        var roles = guild.getSelfMember().getRoles();

        String authorString = MessageFormat.format("({0})", author.getAsMention());
        String content = userContent.replace(selfUser.getAsMention(), "@Raymond")
                .replace(guild.getRoleByBot(selfUser).getAsMention(), "@Raymond");
        for (var role : roles) {
            content = content.replace(role.getAsMention(), content);
        }
        content = String.join(": ", authorString, content);
        var response = chatBot.chat(content);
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
    public void onMessageReceived(MessageReceivedEvent event) {
        // Make sure we only respond to events that occur in a guild
        if (!event.isFromGuild())
            return;
        // This makes sure we only execute our code when someone sends a message with
        // Now we want to exclude messages from bots since we want to avoid command
        // loops in chat!
        // this will include own messages as well for bot accounts
        if (event.getAuthor().isBot())
            return;
        String userContent = event.getMessage().getContentRaw();

        if (event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser())) {
            String[] cmds = ("!chat " + userContent).split(" ");
            chatCommand.accept(event, cmds);
        }
        if (!userContent.startsWith("!"))
            return;
        String[] cmds = userContent.split(" ");

        supportedCommands.getOrDefault(cmds[0].toLowerCase(),
                new iCommand() {
                }).accept(event, cmds);
    }
}
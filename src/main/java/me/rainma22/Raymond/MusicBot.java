package me.rainma22.Raymond;

import me.rainma22.Raymond.commands.*;
import me.rainma22.Raymond.helper.MemberPlaylist;
import me.rainma22.Raymond.helper.SkipCondition;
import me.rainma22.Raymond.llm.MusicToolsChattable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.message.react.MessageReactionAddEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

import org.apache.commons.collections4.map.LRUMap;
import org.apache.commons.collections4.map.LinkedMap;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class MusicBot extends ListenerAdapter {
    private Map<String, iCommand> supportedCommands = new LinkedMap<>();
    private Map<Guild, QueuedMusicHandler> handlerMap = new HashMap<>();
    private Map<Guild, MusicToolsChattable> chatBotMap = new HashMap<>();
    private LRUMap<Long, Consumer<MessageReactionAddEvent>> messageReactionMap = new LRUMap<>(32);
    private LRUMap<MemberPlaylist, SkipCondition> playlistPaginations = new LRUMap<>(64);

    private ChatCommand chatCommand = new ChatCommand(handlerMap, chatBotMap);

    public MusicBot() {
        super();
        supportedCommands.put("!play", new PlayCommand(handlerMap, messageReactionMap, playlistPaginations));
        supportedCommands.put("!playing", new CurrentMusicCommand(handlerMap));
        supportedCommands.put("!queue", new getQueueCommand(handlerMap));
        supportedCommands.put("!skip", new SkipCommand(handlerMap));
        supportedCommands.put("!stop", new StopCommand(handlerMap));
        supportedCommands.put("!volume", new VolumeCommand(handlerMap));
        supportedCommands.put("!seek", new SeekCommand(handlerMap));
        supportedCommands.put("!everything", new EverythingCommand());
        supportedCommands.put("!chat", chatCommand);
        supportedCommands.put("!help", new HelpCommand(supportedCommands));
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
            return;
        }
        if (!userContent.startsWith("!"))
            return;
        String[] cmds = userContent.split(" ");

        supportedCommands.getOrDefault(cmds[0].toLowerCase(),
                new iCommand() {
                }).accept(event, cmds);
    }

    @Override
    public void onMessageReactionAdd(MessageReactionAddEvent event) {
        messageReactionMap.get(event.getMessageIdLong()).accept(event);
    }

}
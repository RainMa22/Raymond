package me.rainma22.raymond.commands;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.message.react.MessageReactionAddEvent;

import org.apache.commons.collections4.map.LRUMap;
import org.apache.commons.collections4.map.LinkedMap;

import me.rainma22.raymond.MusicFinder;
import me.rainma22.raymond.MusicPlayer;
import me.rainma22.raymond.QueuedMusicHandler;
import me.rainma22.raymond.helper.GuildQuery;
import me.rainma22.raymond.helper.MemberPlaylist;
import me.rainma22.raymond.helper.SkipCondition;
import me.rainma22.raymond.llm.MusicToolsChattable;
import me.rainma22.raymond.slashcommands.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class CommandExecutor {
    private final Map<String, iCommand> supportedCommands = new LinkedMap<>();
    private final Map<String, iSlashCommand> supportedSlashCommands = new LinkedMap<>();
    private final Map<Guild, QueuedMusicHandler> handlerMap = new HashMap<>();
    private final Map<Guild, MusicToolsChattable> chatBotMap = new HashMap<>();
    private final LRUMap<Long, Consumer<MessageReactionAddEvent>> messageReactionMap = new LRUMap<>(32);
    private final LRUMap<String, Consumer<ButtonInteractionEvent>> buttonCallbackMap = new LRUMap<>(64);
    private final LRUMap<MemberPlaylist, SkipCondition> playlistPaginations = new LRUMap<>(64);
    private final LRUMap<GuildQuery, SkipCondition> queryPagination = new LRUMap<>(32);
    private final MusicPlayer musicPlayer = new MusicPlayer(this);
    private final MusicFinder musicFinder = new MusicFinder(this);
    private final ChatCommand chatCommand = new ChatCommand(this);
    private final JDA api;

    public CommandExecutor(JDA api) {
        supportedCommands.put("!play", new PlayCommand(this));
        supportedCommands.put("!search", new SearchCommand(this));
        supportedCommands.put("!playing", new CurrentMusicCommand(this));
        supportedCommands.put("!queue", new GetQueueCommand(this));
        supportedCommands.put("!skip", new SkipCommand(this));
        supportedCommands.put("!stop", new StopCommand(this));
        supportedCommands.put("!volume", new VolumeCommand(this));
        supportedCommands.put("!seek", new SeekCommand(this));
        supportedCommands.put("!everything", new EverythingCommand());
        supportedCommands.put("!chat", chatCommand);
        supportedCommands.put("!help", new HelpCommand(supportedCommands));

        supportedSlashCommands.put("play", new PlaySlashCommand(this));
        supportedSlashCommands.put("search", new SearchSlashCommand(this));
        supportedSlashCommands.put("playing", new CurrentMusicSlashCommand(this));
        supportedSlashCommands.put("queue", new QueueSlashCommand(this));
        supportedSlashCommands.put("skip", new SkipSlashCommand(this));
        supportedSlashCommands.put("stop", new StopSlashCommand(this));
        supportedSlashCommands.put("volume", new VolumeSlashCommand(this));
        supportedSlashCommands.put("seek", new SeekSlashCommand(this));
        supportedSlashCommands.put("everything", new EverythingSlashCommand());
        supportedSlashCommands.put("chat", new ChatSlashCommand(this));
        supportedSlashCommands.put("help", new HelpSlashCommand(supportedCommands));

        this.api = api;
        supportedSlashCommands.values().stream()
                .map(iSlashCommand::asSlashCommand)
                .filter(x -> x != null)
                .map(api::upsertCommand)
                .forEach(action -> action.queue());
    }

    public void execute(MessageReceivedEvent event) {
        String userContent = event.getMessage().getContentRaw();

        // Map mentions and @'s as a chat command'
        if (event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser())) {
            String[] cmds = ("!chat " + userContent).split(" ");
            chatCommand.accept(event, cmds);
            return;
        }
        if (!userContent.startsWith("!")) {
            return;
        }
        String[] cmds = userContent.split(" ");

        supportedCommands.getOrDefault(cmds[0].toLowerCase(),
                new iCommand() {
                }).accept(event, cmds);
    }

    public void execute(SlashCommandInteractionEvent event) {
        String key = event.getName().toLowerCase();
        iSlashCommand command = supportedSlashCommands.get(key);
        if (command == null) {
            event.reply("No Such Command: /" + event.getName()).setEphemeral(true).queue();
            return;
        }
        command.accept(event);
    }

    public void handleButton(ButtonInteractionEvent event) {
        Consumer<ButtonInteractionEvent> handler = buttonCallbackMap.get(event.getComponentId());
        if (handler != null) {
            handler.accept(event);
        }
    }

    public void addButtonCallback(String componentId, Consumer<ButtonInteractionEvent> callback) {
        buttonCallbackMap.put(componentId, callback);
    }

    public Consumer<ButtonInteractionEvent> removeButtonCallback(String componentId) {
        return buttonCallbackMap.remove(componentId);
    }

    public void handleReaction(MessageReactionAddEvent event) {
        Consumer<MessageReactionAddEvent> handler = messageReactionMap.get(event.getMessageIdLong());
        if (handler != null) {
            handler.accept(event);
        }
    }

    public MusicPlayer getMusicPlayer() {
        return musicPlayer;
    }

    public MusicFinder getMusicFinder() {
        return musicFinder;
    }

    public void addHandler(Guild guild, QueuedMusicHandler handler) {
        handlerMap.put(guild, handler);
    }

    public QueuedMusicHandler getHandler(Guild guild) {
        return handlerMap.get(guild);
    }

    public QueuedMusicHandler removeHandler(Guild guild) {
        return handlerMap.remove(guild);
    }

    public void addChatBot(Guild guild, MusicToolsChattable chatBot) {
        chatBotMap.put(guild, chatBot);
    }

    public MusicToolsChattable getChatBot(Guild guild) {
        return chatBotMap.get(guild);
    }

    public void addReactionCallback(Long messageId, Consumer<MessageReactionAddEvent> callback) {
        messageReactionMap.put(messageId, callback);
    }

    public Consumer<MessageReactionAddEvent> removeReactionCallback(Long messageId) {
        return messageReactionMap.remove(messageId);
    }

    public void addPlaylistPagination(MemberPlaylist memberPlaylist, SkipCondition skipCondition) {
        playlistPaginations.put(memberPlaylist, skipCondition);
    }

    public SkipCondition getPlaylistPagination(MemberPlaylist memberPlaylist) {
        return playlistPaginations.get(memberPlaylist);
    }

    public SkipCondition removePlaylistPagination(MemberPlaylist memberPlaylist) {
        return playlistPaginations.remove(memberPlaylist);
    }

    public void addQueryPagination(GuildQuery guildQuery, SkipCondition skipCondition) {
        queryPagination.put(guildQuery, skipCondition);
    }

    public SkipCondition getQueryPagination(GuildQuery guildQuery) {
        return queryPagination.get(guildQuery);
    }

    public SkipCondition removeQueryPagination(GuildQuery guildQuery) {
        return queryPagination.remove(guildQuery);
    }
}

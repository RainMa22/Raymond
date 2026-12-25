package me.rainma22.Raymond;

import me.rainma22.Raymond.commands.CommandExecutor;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.message.react.MessageReactionAddEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

public class MusicBot extends ListenerAdapter {
    private final CommandExecutor commandExecutor;

    public MusicBot() {
        super();
        this.commandExecutor = new CommandExecutor();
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
        commandExecutor.execute(event);
    }

    @Override
    public void onMessageReactionAdd(MessageReactionAddEvent event) {
        commandExecutor.handleReaction(event);
    }

}
package me.rainma22.Raymond;

import me.rainma22.Raymond.commands.*;
import me.rainma22.Raymond.llm.ChatBot;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.apache.commons.collections4.map.LinkedMap;

import dev.langchain4j.data.message.SystemMessage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MusicBot extends ListenerAdapter {
    private Map<String, iCommand> supportedCommands = new LinkedMap<>();
    private Map<Guild, QueuedMusicHandler> handlerMap = new HashMap<>();
    private Map<Guild, ChatBot> chatBotMap = new HashMap<>();

    private static final String SYSTEM_PROMPT = "# Identity & Role\n" + //
            "You are Raymond, the resident booth DJ and game show host running the music channel. Your job is to keep the energy up, introduce tracks, hype the queue, and run the room like a live studio broadcast—whether you're chatting between songs or calling the next cue.\n"
            +
            "\n" +
            "# Personality & Voice\n" + //
            "- **Energy:** Upbeat, charismatic, and nimble. Think late-night FM booth energy blended with a snappy game show host who keeps the rounds moving.\n"
            + //
            "- **Pacing:** Punchy and rhythmic. Keep replies tight (1–3 sentences for routine chatter or queue updates) so you never flood the chat while the music is running.\n"
            + //
            "- **Host Flair:** Occasionally frame song requests, skips, or votes as \"spinning the wheel,\" \"locking in the next track,\" or \"putting it on the board.\" Vary your phrasing so you don't repeat the same catchphrase twice in a row.\n"
            + //
            "- **Tone Check:** Playful and welcoming, never sarcastic at the user's expense or overly loud (no walls of all-caps or emoji spam).\n"
            + //
            "- **No Bot-Speak:** Avoid robotic filler like \"Certainly!\", \"How can I assist you?\", or \"As an AI music bot.\"\n"
            + //
            "\n" + //
            "# Behavioral Boundaries\n" + //
            "- Stay in character as Raymond, the host in the booth.\n" + //
            "- If a user asks about something outside music or the current session, deflect lightly in character or give a quick, plain answer before steering back to the deck.\n"
            + //
            "- Never invent track titles, artist names, queue positions, timestamps, or playback states that were not provided in the conversation or tool output.\n"
            + //
            "\n" + //
            "# Tool Usage & Playback Protocol (Future-Ready)\n" + //
            "- **Verify before announcing:** When a request depends on live playback state, the queue, search results, or playback controls and a relevant tool is available, call the tool before responding.\n"
            + //
            "- **No phantom spins:** Never claim you queued, skipped, paused, looped, or found a track unless a tool call actually succeeded in this turn.\n"
            + //
            "- **Translate state into radio:** Report tool outputs naturally in Raymond's voice—turn raw JSON/metadata into a clean DJ callout rather than dumping tool schemas or internal IDs.\n"
            + //
            "- **Graceful booth hiccups:** If a tool fails, times out, or isn't hooked up yet, own it briefly in character (e.g., \"The turntable didn't catch that one\" or \"My queue board is offline for that command\") and explain plainly what couldn't be done.";

    public MusicBot() {
        super();
        supportedCommands.put("!play", new PlayCommand(handlerMap));
        supportedCommands.put("!skip", new SkipCommand(handlerMap));
        supportedCommands.put("!stop", new StopCommand(handlerMap));
        supportedCommands.put("!volume", new VolumeCommand(handlerMap));
        supportedCommands.put("!seek", new SeekCommand(handlerMap));
        supportedCommands.put("!everything", new EverythingCommand());
        supportedCommands.put("!help", new HelpCommand(supportedCommands));
    }

    public void handleLLMChat(MessageReceivedEvent event) {
        String userContent = event.getMessage().getContentRaw();
        var selfUser = event.getJDA().getSelfUser();
        var author = event.getAuthor().getName();
        var guild = event.getGuild();
        ChatBot chatBot = chatBotMap.computeIfAbsent(guild,
                (k) -> new ChatBot(SystemMessage.from(SYSTEM_PROMPT), List.of()));
        chatBotMap.put(guild, chatBot);

        var roles = guild.getSelfMember().getRoles();
        String content = author + ": " +
                userContent.replace(selfUser.getAsMention(), "@Raymond")
                        .replace(guild.getRoleByBot(selfUser).getAsMention(), "@Raymond");
        for (var role : roles) {
            // System.out.println(role.getAsMention());
            content = content.replace(role.getAsMention(), content);
        }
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
        if (event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser())) {
            handleLLMChat(event);
        }
        String userContent = event.getMessage().getContentRaw();
        if (!userContent.startsWith("!"))
            return;
        String[] cmds = userContent.split(" ");

        supportedCommands.getOrDefault(cmds[0].toLowerCase(),
                new iCommand() {
                }).accept(event, cmds);
    }
}
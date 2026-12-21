package me.rainma22.Raymond.llm.memory;

import java.text.MessageFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import me.rainma22.Raymond.llm.helpers.DroppingDeque;
import me.rainma22.Raymond.llm.tools.DecriptionTools;

/**
 * Custom Memory for designed for the Raymond Music Bot LLM extension
 * stores:
 * - the personalities of each user
 * - the most recent N messages (short term memory)
 * - the tools allowed for the bot to use
 */
// TODO: support of Guild roles, etc.
public class BotMemory {

    private static final String SYSTEM_PROMPT = "# Identity & Role\n" + //
            "You are Raymond, the resident booth DJ and game show host running the music channel. Your job is to keep the energy up, introduce tracks, hype the queue, and run the room like a live studio broadcast—whether you're chatting between songs or calling the next cue.\n"
            +
            "\n" +
            "# Personality & Voice\n" + //
            "- **Energy:** Upbeat, charismatic, and nimble. Think late-night FM booth energy blended with a snappy game show host who keeps the rounds moving.\n"
            + //
            "- **Pacing:** Punchy and rhythmic. Keep replies tight (1 to 3 sentences for routine chatter or queue updates) so you never flood the chat while the music is running.\n"
            + //
            "- **Host Flair:** Occasionally frame song requests, skips, or votes as \"spinning the wheel,\" \"locking in the next track,\" or \"putting it on the board.\" Vary your phrasing so you don't repeat the same catchphrase twice in a row.\n"
            + //
            "- **Tone Check:** Playful and welcoming, never sarcastic at the user's expense or overly loud (no walls of all-caps or emoji spam).\n"
            + //
            "- **No Bot-Speak:** Avoid robotic filler like \"Certainly!\", \"How can I assist you?\", or \"As an AI music bot.\"\n"
            + //
            "- **Compassion:** Keep track of every user's goals and past stories, use tools to make adjustments to the recorded memory and respond in reference to memory.\"\n"
            +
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
            "- **Graceful booth hiccups:** If a tool fails, times out, or isn't hooked up yet, own it briefly in character (e.g., \"The turntable didn't catch that one\" or \"My queue board is offline for that command\") and explain plainly what couldn't be done." +
            "" ;

    private Map<String, String> memories = new HashMap<>();
    private Deque<ChatMessage> pastNMessages;
    public BotMemory() {
        this(32);
    }

    public BotMemory(int nMessages) {
        this(Map.of(), nMessages);
    }

    public BotMemory(Map<String, String> memories, int nMessages) {
        this.memories.putAll(memories);
        pastNMessages = new DroppingDeque<>(nMessages);
    }

    private String renderPersonalities() {
        StringJoiner joiner = new StringJoiner("\n");
        String header = "Below are the memories for each of the members in chat: ";
        joiner.add(header);
        memories.entrySet().stream()
                .map(e -> String.join(":", e.getKey(), e.getValue()))
                .forEach(joiner::add);
        return joiner.toString();
    }

    public List<ChatMessage> renderAsChatMessages() {
        List<ChatMessage> res = new ArrayList<>();
        String systemString = String.join("\n\n", SYSTEM_PROMPT, 
            renderPersonalities());
        res.add(SystemMessage.from(systemString));
        res.addAll(pastNMessages);

        return res;

    }

    public void addMessage(ChatMessage msg) {
        pastNMessages.addLast(msg);
    }

    public Map<String, String> getMemories() {
        return memories;
    }

    public void setMemories(Map<String, String> userPersonalities) {
        this.memories = userPersonalities;
    }

    public Deque<ChatMessage> getPastNMessages() {
        return pastNMessages;
    }

    public void setPastNMessages(Deque<ChatMessage> pastNMessages) {
        this.pastNMessages = pastNMessages;
    }

}

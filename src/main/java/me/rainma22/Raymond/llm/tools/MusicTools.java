package me.rainma22.Raymond.llm.tools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import me.rainma22.Raymond.commands.CommandExecutor;
import me.rainma22.Raymond.commands.PlayCommand;
import me.rainma22.Raymond.commands.SeekCommand;
import me.rainma22.Raymond.commands.SkipCommand;
import me.rainma22.Raymond.commands.StopCommand;
import me.rainma22.Raymond.commands.VolumeCommand;
import me.rainma22.Raymond.commands.getQueueCommand;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;

import org.json.JSONObject;

public class MusicTools {
    private final Guild guild;
    private final CommandExecutor commandExecutor;
    private final PlayCommand playCommand;
    private final SkipCommand skipCommand;
    private final SeekCommand seekCommand;
    private final StopCommand stopCommand;
    private final VolumeCommand volumeCommand;
    private final getQueueCommand getQueueCommand;
    private User currentUser;
    private MessageChannelUnion currentChannel;

    public MusicTools(Guild guild, CommandExecutor commandExecutor) {
        this.guild = guild;
        this.commandExecutor = commandExecutor;
        this.playCommand = new PlayCommand(commandExecutor.getMusicPlayer());
        this.skipCommand = new SkipCommand(commandExecutor);
        this.seekCommand = new SeekCommand(commandExecutor);
        this.stopCommand = new StopCommand(commandExecutor);
        this.volumeCommand = new VolumeCommand(commandExecutor);
        this.getQueueCommand = new getQueueCommand(commandExecutor);
    }

    public void setContext(User user, MessageChannelUnion channel) {
        this.currentUser = user;
        this.currentChannel = channel;
    }

    public String QueueMusicJson(JSONObject json) {
        return QueueMusic(json.getString("userId"), json.getString("song"));
    }

    @Tool("Queues a song URL to play on behalf of the user, equivalent to issuing a play command.")
    public String QueueMusic(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId,
            @P(name = "song", description = "the song URL to queue") String song) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        Member member = guild.getMember(currentUser);
        if (member == null) {
            return "User is not a member of guild: " + guild.getName();
        }
        if (currentChannel == null && commandExecutor.getHandler(guild) == null) {
            return "Unable to start music: no channel context set via setContext.";
        }
        return playCommand.play(guild, member, currentChannel != null ? currentChannel.asTextChannel() : null, song);
    }

    public String SkipMusicJson(JSONObject json) {
        return SkipMusic(json.getString("userId"));
    }

    @Tool("Skips the currently playing song in the queue on behalf of the user, equivalent to issuing a skip command.")
    public String SkipMusic(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        return skipCommand.skip(guild);
    }

    public String SeekJson(JSONObject json) {
        return Seek(json.getString("userId"), json.getString("timeStamp"));
    }

    @Tool("Seeks the currently playing song to a timestamp on behalf of the user, equivalent to issuing a seek command.")
    public String Seek(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId,
            @P(name = "timeStamp", description = "timestamp in [[hour]H][[minute]M][[second]S] format") String timeStamp) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        return seekCommand.seek(guild, timeStamp);
    }

    public String StopMusicJson(JSONObject json) {
        return StopMusic(json.getString("userId"));
    }

    @Tool("Stops playback and clears the current queue on behalf of the user, equivalent to issuing a stop command.")
    public String StopMusic(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        String result = stopCommand.stop(guild);
        return result != null ? result : "Music stopped and queue cleared.";
    }

    public String ViewQueueJson(JSONObject json) {
        return ViewQueue(json.getString("userId"));
    }

    @Tool("Returns the currently queued songs for the user.")
    public String ViewQueue(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        return getQueueCommand.getQueueString(guild);
    }

    public String SearchMusicJson(JSONObject json) {
        return SearchMusic(json.getString("userId"), json.getString("song_name"));
    }

    @Tool("Searches for songs by name on behalf of the user.")
    public String SearchMusic(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId,
            @P(name = "song_name", description = "the name of the song to search for") String song_name) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        return "SearchMusic is not implemented yet.";
    }

    public String GetVolumeToolJson(JSONObject json) {
        return GetVolumeTool(json.getString("userId"));
    }

    @Tool("Gets the current volume percentage of the bot for this guild.")
    public String GetVolumeTool(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        return volumeCommand.getVolume(guild);
    }

    public String SetVolumeToolJson(JSONObject json) {
        return SetVolumeTool(json.getString("userId"), json.getFloat("volume"));
    }

    @Tool("Sets the volume percentage of the bot (0 to 150) on behalf of the user.")
    public String SetVolumeTool(
            @P(name = "userId", description = "the user's Discord ID or mention") String userId,
            @P(name = "volume", description = "desired volume percentage between 0 and 150") float volume) {
        String authError = checkAuthorization(userId);
        if (authError != null) {
            return authError;
        }
        return volumeCommand.setVolume(guild, volume);
    }

    private String checkAuthorization(String userId) {
        if (currentUser == null) {
            return "Unauthorized: no user context set via setContext.";
        }
        if (!isAuthorizedUser(userId)) {
            return "Unauthorized: cannot perform music operations on behalf of another user.";
        }
        return null;
    }

    private boolean isAuthorizedUser(String userId) {
        if (userId == null) {
            return false;
        }
        String normalized = userId.trim();
        if (normalized.equals(currentUser.getId()) || normalized.equals(currentUser.getAsMention())) {
            return true;
        }
        if (normalized.startsWith("<@") && normalized.endsWith(">")) {
            String inner = normalized.substring(2, normalized.length() - 1);
            if (inner.startsWith("!")) {
                inner = inner.substring(1);
            }
            return inner.equals(currentUser.getId());
        }
        return false;
    }
}

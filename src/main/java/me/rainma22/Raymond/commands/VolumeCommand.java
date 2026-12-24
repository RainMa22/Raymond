package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.QueuedMusicHandler;
import me.rainma22.Raymond.options.GuildOptions;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

import java.io.IOException;
import java.util.Map;

public class VolumeCommand implements iCommand{
    private final Map<Guild, QueuedMusicHandler> handlerMap;
    private static final int VOLUME_MAX = 150;
    private static final String USAGE_MSG = String.format("To change volume: `!volume [0-%d]`", VOLUME_MAX);
    private static final String VOLUME_SET_MSG = "Volume Set to %.2f%%";
    private static final String BAD_COMMAND_ERR = "Bad Volume Command!";
    private static final String VOLUME_OUT_OF_RANGE_ERR = "Desired Volume not in valid range!";
    private static final String NO_MUSIC_PLAYING_ERR = "No Music is Playing!";
    private GuildOptions guildOptions;

    public VolumeCommand(Map<Guild,QueuedMusicHandler> handlerMap){
        this.handlerMap = handlerMap;
        guildOptions = GuildOptions.getGuildOptions();
    }

    private void printUsage(TextChannel channel){
        channel.sendMessage(USAGE_MSG).queue();
    }

    @Override
    public void accept(MessageReceivedEvent event, String[] cmds) {
        MessageChannelUnion msgChannel = event.getChannel();
        if (cmds.length != 2) {
            event.getMessage().reply(getVolume(event.getGuild())).queue();
            printUsage(msgChannel.asTextChannel());
            return;
        }
        float volume = Float.parseFloat(cmds[1]);
        String result = setVolume(event.getGuild(), volume);
        msgChannel.sendMessage(result).queue();
        if (VOLUME_OUT_OF_RANGE_ERR.equals(result)) {
            printUsage(msgChannel.asTextChannel());
        }
    }

    public String getVolume(Guild guild) {
        int currentVolumePercent = Math.round(guildOptions.getVolumeOf(guild) * 100);
        return "Current Volume is " + currentVolumePercent + "%";
    }

    public String setVolume(Guild guild, float volume) {
        if (volume < 0 || volume > VOLUME_MAX) {
            return VOLUME_OUT_OF_RANGE_ERR;
        }
        QueuedMusicHandler handler = handlerMap.getOrDefault(guild, null);
        if (handler == null) {
            return NO_MUSIC_PLAYING_ERR;
        }
        handler.setVolume(volume / 100);
        guildOptions.setVolumeOf(guild, volume / 100);
        try {
            guildOptions.save();
        } catch (IOException ignored) {
            //...
        }
        return String.format(VOLUME_SET_MSG, volume);
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Sets the volume of the bot.", USAGE_MSG);
    }

}

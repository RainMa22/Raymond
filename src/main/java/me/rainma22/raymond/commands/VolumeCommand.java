package me.rainma22.raymond.commands;

import me.rainma22.raymond.MusicPlayer;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class VolumeCommand implements iCommand{
    private final CommandExecutor commandExecutor;
    private static final String USAGE_MSG = String.format("To change volume: `!volume [0-%d]`", MusicPlayer.VOLUME_MAX);

    public VolumeCommand(CommandExecutor commandExecutor){
        this.commandExecutor = commandExecutor;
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
        if (MusicPlayer.VOLUME_OUT_OF_RANGE_ERR.equals(result)) {
            printUsage(msgChannel.asTextChannel());
        }
    }

    public String getVolume(Guild guild) {
        return commandExecutor.getMusicPlayer().getVolume(guild);
    }

    public String setVolume(Guild guild, float volume) {
        return commandExecutor.getMusicPlayer().setVolume(guild, volume);
    }

    @Override
    public String getDescription(String separator) {
        return String.join(separator, "Sets the volume of the bot.", USAGE_MSG);
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("volume", getDescription("\0").split("\0")[0])
                .addOption(OptionType.NUMBER, "volume", "Desired volume percentage (0-150)", false);
    }

}

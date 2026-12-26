package me.rainma22.raymond.slashcommands;

import java.text.MessageFormat;

import me.rainma22.raymond.commands.CommandExecutor;
import me.rainma22.raymond.llm.MemoryChatBot;
import me.rainma22.raymond.llm.MusicToolsChattable;
import me.rainma22.raymond.llm.tools.DiscordTools;
import me.rainma22.raymond.llm.tools.MusicTools;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class ChatSlashCommand implements iSlashCommand {
    private final CommandExecutor commandExecutor;

    public ChatSlashCommand(CommandExecutor commandExecutor) {
        this.commandExecutor = commandExecutor;
    }

    @Override
    public void accept(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption("message");
        String userContent = option != null ? option.getAsString() : "";
        if (userContent.isBlank()) {
            event.reply("Please provide a message to send to the LLM.").queue();
            return;
        }
        var selfUser = event.getJDA().getSelfUser();
        var guild = event.getGuild();
        var author = event.getUser();
        var channel = event.getChannel();

        event.deferReply(false).queue(hook -> {
            MusicToolsChattable chatBot = commandExecutor.getChatBot(guild);
            if (chatBot == null) {
                var bot = new MemoryChatBot(guild);
                bot.setMusicTools(
                        new MusicTools(guild, commandExecutor.getMusicPlayer(), commandExecutor.getMusicFinder()));
                bot.setDiscordTools(new DiscordTools(guild));
                chatBot = bot;
                commandExecutor.addChatBot(guild, chatBot);
            }

            var roles = guild.getSelfMember().getRoles();
            String response;
            synchronized (chatBot) {
                chatBot.getMusicTools().setContext(author, channel);
                String authorString = MessageFormat.format("({0})", author.getAsMention());
                String content = userContent.replace(selfUser.getAsMention(), "@Raymond");
                var botRole = guild.getRoleByBot(selfUser);
                if (botRole != null) {
                    content = content.replace(botRole.getAsMention(), "@Raymond");
                }
                for (var role : roles) {
                    content = content.replace(role.getAsMention(), "@Raymond");
                }
                content = String.join(": ", authorString, content);
                response = chatBot.chat(content);
            }

            for (int chars = 0; chars < response.length(); chars += 2000) {
                String chunk = response.substring(chars, Math.min(response.length(), chars + 2000));
                if (chars == 0) {
                    hook.editOriginal(chunk).queue();
                } else {
                    hook.sendMessage(chunk).queue();
                }
            }
        });
    }

    @Override
    public CommandData asSlashCommand() {
        return Commands.slash("chat", "Chat with an LLM")
                .addOption(OptionType.STRING, "message", "message to send to the llm");
    }
}

package me.rainma22.Raymond;

import me.rainma22.Raymond.commands.*;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.apache.commons.collections4.map.LinkedMap;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.openai.OpenAiChatModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MusicBot extends ListenerAdapter {
    private Map<String, iCommand> supportedCommands = new LinkedMap<>();
    private Map<Guild, QueuedMusicHandler> handlerMap = new HashMap<>();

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
            var selfUser = event.getJDA().getSelfUser();
            var author = event.getAuthor().getName();
            var guild = event.getGuild();
            var model = OpenAiChatModel.builder()
                    .apiKey("a")
                    .baseUrl("http://localhost:9931")
                    .modelName("any")
                    .reasoningEffort("none") // tools with this model need it, see Get Started
                    .build();
            List<ChatMessage> messages = new ArrayList<>();
            messages.add(SystemMessage.from("Your name is Raymond"));
            var roles = guild.getSelfMember().getRoles();
            String content = author + ": " + 
                userContent.replace(selfUser.getAsMention(), "@Raymond")
                    .replace(guild.getRoleByBot(selfUser).getAsMention(), "@Raymond");
            for(var role: roles){
                System.out.println(role.getAsMention());
                content = content.replace(role.getAsMention(), content);
            }
            System.out.println(content);


            messages.add(UserMessage.from(content));

            var response = model.chat(messages).aiMessage().text();
            for (int chars = 0; chars < response.length(); chars+=2000) {
                String chunk = response.substring(chars, Math.min(response.length(), chars+2000));
                if(chars == 0){
                    event.getMessage().reply(chunk).queue();
                } else {
                    event.getChannel().sendMessage(chunk).queue();
                }
            }
        }
        if (!userContent.startsWith("!"))
            return;
        String[] cmds = userContent.split(" ");

        supportedCommands.getOrDefault(cmds[0].toLowerCase(),
                new iCommand() {
                }).accept(event, cmds);
    }
}
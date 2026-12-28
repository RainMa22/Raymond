package me.rainma22.raymond.utils;

import me.rainma22.raymond.options.PersonaOptions;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;

/**
 * Normalizes bot and bot-role mentions in user messages to the configured persona name.
 */
public final class PersonaNormalizer {
    private PersonaNormalizer() {
    }

    public static String normalize(String userContent, Guild guild, User selfUser) {
        return normalize(userContent, guild, selfUser, PersonaOptions.getPersonaOptions().getPersonaName());
    }

    static String normalize(String userContent, Guild guild, User selfUser, String personaName) {
        if (userContent == null) {
            return null;
        }
        String personaMention = "@" + personaName;
        String content = userContent.replace(selfUser.getAsMention(), personaMention);
        if (guild != null) {
            Role botRole = guild.getRoleByBot(selfUser);
            if (botRole != null) {
                content = content.replace(botRole.getAsMention(), personaMention);
            }
            for (Role role : guild.getSelfMember().getRoles()) {
                content = content.replace(role.getAsMention(), personaMention);
            }
        }
        return content;
    }
}

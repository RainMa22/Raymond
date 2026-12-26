package me.rainma22.Raymond.llm.tools;

import java.util.Optional;

import org.json.JSONObject;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;

public class DiscordTools {
    private final Guild guild;

    public DiscordTools(Guild guild) {
        this.guild = guild;
    }

    public String getEffectiveNameJson(JSONObject json) {
        return getEffectiveName(json.getString("userId"));
    }

    @Tool("Gets the effective display name of a Discord user in this server given their userId.")
    public String getEffectiveName(
            @P(name = "userId", description = "the user's Discord snowflake ID or mention") String userId) {
        Optional<String> normalized = UserIdValidator.normalize(userId);
        if (normalized.isEmpty()) {
            return "Invalid Discord userId: '" + userId
                    + "'. Expected a numeric Discord snowflake ID or mention (e.g. 123456789012345678 or <@123456789012345678>).";
        }

        Optional<Member> member = UserIdValidator.resolveMember(guild, normalized.get());
        if (member.isEmpty()) {
            return "User not found in guild for userId: " + normalized.get();
        }
        return member.get().getEffectiveName();
    }
}

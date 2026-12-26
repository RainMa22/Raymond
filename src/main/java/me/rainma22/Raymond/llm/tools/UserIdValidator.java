package me.rainma22.Raymond.llm.tools;

import java.util.Optional;
import java.util.regex.Pattern;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;

/**
 * Validates and normalizes Discord user IDs and mentions, including guild
 * membership verification.
 */
public final class UserIdValidator {
    private static final Pattern SNOWFLAKE_PATTERN = Pattern.compile("^\\d{17,20}$");

    private UserIdValidator() {
    }

    /**
     * Validates a Discord user ID (raw snowflake) or mention ({@code <@id>} /
     * {@code <@!id>}) and returns the normalized numeric snowflake ID string.
     *
     * @param userId raw user ID or Discord mention
     * @return the normalized numeric snowflake ID, or empty if invalid
     */
    public static Optional<String> normalize(String userId) {
        if (userId == null) {
            return Optional.empty();
        }
        String candidate = userId.trim();
        if (candidate.startsWith("<@") && candidate.endsWith(">")) {
            candidate = candidate.substring(2, candidate.length() - 1);
            if (candidate.startsWith("!")) {
                candidate = candidate.substring(1);
            }
        }
        if (!SNOWFLAKE_PATTERN.matcher(candidate).matches()) {
            return Optional.empty();
        }
        try {
            Long.parseUnsignedLong(candidate);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        return Optional.of(candidate);
    }

    /**
     * Returns whether the given string is a syntactically valid Discord user ID or
     * mention.
     */
    public static boolean isValid(String userId) {
        return normalize(userId).isPresent();
    }

    /**
     * Validates and returns the normalized numeric Discord user ID, throwing
     * {@link IllegalArgumentException} if syntactically invalid.
     */
    public static String requireValid(String userId) {
        return normalize(userId).orElseThrow(() -> new IllegalArgumentException(
                "Invalid Discord userId: '" + userId
                        + "'. Expected a numeric Discord snowflake ID or mention (e.g. 123456789012345678 or <@123456789012345678>)."));
    }

    /**
     * Validates {@code userId} and attempts to retrieve the corresponding
     * {@link Member} from {@code guild} (checking cache first, then REST).
     *
     * @param guild  the Discord guild to look up the member in
     * @param userId raw user ID or Discord mention
     * @return the resolved {@link Member}, or empty if invalid or not retrievable
     */
    public static Optional<Member> resolveMember(Guild guild, String userId) {
        if (guild == null) {
            return Optional.empty();
        }
        Optional<String> normalized = normalize(userId);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }
        String id = normalized.get();
        Member member = guild.getMemberById(id);
        if (member != null) {
            return Optional.of(member);
        }
        try {
            return Optional.ofNullable(guild.retrieveMemberById(id).complete());
        } catch (ErrorResponseException ignored) {
            return Optional.empty();
        }
    }

    /**
     * Returns whether {@code userId} is valid and resolves to a {@link Member} in
     * {@code guild}.
     */
    public static boolean isValidMember(Guild guild, String userId) {
        return resolveMember(guild, userId).isPresent();
    }

    /**
     * Validates {@code userId} and retrieves the corresponding {@link Member} from
     * {@code guild}, throwing {@link IllegalArgumentException} if invalid or not
     * found in the guild.
     */
    public static Member requireValidMember(Guild guild, String userId) {
        String id = requireValid(userId);
        if (guild == null) {
            throw new IllegalArgumentException("Cannot validate userId '" + id + "': no guild configured.");
        }
        return resolveMember(guild, id).orElseThrow(() -> new IllegalArgumentException(
                "Invalid userId '" + id + "': could not retrieve a member from guild " + guild.getName() + "."));
    }
}

package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.Utils.Emojis;
import me.rainma22.Raymond.elicitation.BinaryElicitation;
import me.rainma22.Raymond.elicitation.ElicitationVisitor;
import me.rainma22.Raymond.elicitation.NumberedOptionElicitation;
import me.rainma22.Raymond.elicitation.PagedNumberedOptionElicitation;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.exceptions.PermissionException;

public class CommandElicitationVisitor implements ElicitationVisitor<String, Void> {
    private static final String INSUFFICIENT_PERMISSION_STRING =
            "Insufficent permission when trying to edit reaction poll. Please re-add Raymond for the best experience!";

    private final CommandExecutor commandExecutor;
    private final Message message;
    private final Member member;

    public CommandElicitationVisitor(CommandExecutor commandExecutor, Message message, Member member) {
        this.commandExecutor = commandExecutor;
        this.message = message;
        this.member = member;
    }

    @Override
    public Void visit(BinaryElicitation<String> elicitation) {
        message.addReaction(Emojis.CHECK).queue();
        message.addReaction(Emojis.CANCEL).queue();
        commandExecutor.addReactionCallback(message.getIdLong(), reactionEvent -> {
            if (!reactionEvent.getMember().equals(member)) {
                return;
            }
            String response;
            if (reactionEvent.getEmoji().equals(Emojis.CHECK)) {
                response = elicitation.apply(true);
            } else if (reactionEvent.getEmoji().equals(Emojis.CANCEL)) {
                response = elicitation.apply(false);
            } else {
                return;
            }
            finalizeResponse(response);
        });
        return null;
    }

    @Override
    public Void visit(NumberedOptionElicitation<String> elicitation) {
        int optionCount = Math.min(elicitation.getOptions().size(), Emojis.ByNumber.size());
        if (optionCount == 0) {
            return null;
        }
        for (int i = 0; i < optionCount; i++) {
            message.addReaction(Emojis.ByNumber.get(i)).queue();
        }
        commandExecutor.addReactionCallback(message.getIdLong(), reactionEvent -> {
            if (!reactionEvent.getMember().equals(member)) {
                return;
            }
            int index = Emojis.ByNumber.indexOf(reactionEvent.getEmoji());
            if (index < 0 || index >= optionCount) {
                return;
            }
            String response = elicitation.apply(index);
            finalizeResponse(response);
        });
        return null;
    }

    @Override
    public Void visit(PagedNumberedOptionElicitation<String> elicitation) {
        int optionCount = Math.min(elicitation.getOptions().size(), Emojis.ByNumber.size());
        boolean hasPrev = elicitation.getPreviousPageCallback() != null;
        boolean hasNext = elicitation.getNextPageCallback() != null;
        if (optionCount == 0 && !hasPrev && !hasNext) {
            return null;
        }
        for (int i = 0; i < optionCount; i++) {
            message.addReaction(Emojis.ByNumber.get(i)).queue();
        }
        if (hasPrev) {
            message.addReaction(Emojis.LEFT).queue();
        }
        if (hasNext) {
            message.addReaction(Emojis.RIGHT).queue();
        }
        commandExecutor.addReactionCallback(message.getIdLong(), reactionEvent -> {
            if (!reactionEvent.getMember().equals(member)) {
                return;
            }
            var emoji = reactionEvent.getEmoji();
            String response;
            if (hasPrev && emoji.equals(Emojis.LEFT)) {
                response = elicitation.apply(elicitation.getPreviousPageIndex());
            } else if (hasNext && emoji.equals(Emojis.RIGHT)) {
                response = elicitation.apply(elicitation.getNextPageIndex());
            } else {
                int index = Emojis.ByNumber.indexOf(emoji);
                if (index < 0 || index >= optionCount) {
                    return;
                }
                response = elicitation.apply(index);
            }
            finalizeResponse(response);
        });
        return null;
    }

    private void finalizeResponse(String response) {
        try {
            message.clearReactions().queue();
            message.editMessage(response).queue();
        } catch (PermissionException e) {
            message.reply(String.join("\n\n", response, INSUFFICIENT_PERMISSION_STRING)).queue();
        }
        commandExecutor.removeReactionCallback(message.getIdLong());
    }
}

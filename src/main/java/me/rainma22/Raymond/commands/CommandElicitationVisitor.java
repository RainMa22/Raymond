package me.rainma22.Raymond.commands;

import me.rainma22.Raymond.Utils.Emojis;
import me.rainma22.Raymond.elicitation.BinaryElicitation;
import me.rainma22.Raymond.elicitation.ElicitationIntermediate;
import me.rainma22.Raymond.elicitation.ElicitationResult;
import me.rainma22.Raymond.elicitation.ElicitationVisitor;
import me.rainma22.Raymond.elicitation.NumberedOptionElicitation;
import me.rainma22.Raymond.elicitation.PagedNumberedOptionElicitation;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.exceptions.PermissionException;

public class CommandElicitationVisitor implements ElicitationVisitor<String, Void> {
    private static final String INSUFFICIENT_PERMISSION_STRING = "Insufficent permission when trying to edit reaction poll. Please re-add Raymond for the best experience!";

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
            ElicitationResult<String> result;
            if (reactionEvent.getEmoji().equals(Emojis.CHECK)) {
                result = elicitation.apply(true);
            } else if (reactionEvent.getEmoji().equals(Emojis.CANCEL)) {
                result = elicitation.apply(false);
            } else {
                return;
            }
            handleResult(result);
        });
        return null;
    }

    @Override
    public Void visit(NumberedOptionElicitation<String> elicitation) {
        int optionCount = Math.min(elicitation.getOptions().size(), Emojis.ByNumber.size() - 1);
        if (optionCount == 0) {
            return null;
        }
        for (int i = 0; i < optionCount; i++) {
            message.addReaction(Emojis.ByNumber.get(i + 1)).queue();
        }
        commandExecutor.addReactionCallback(message.getIdLong(), reactionEvent -> {
            if (!reactionEvent.getMember().equals(member)) {
                return;
            }
            int index = Emojis.ByNumber.indexOf(reactionEvent.getEmoji()) - 1;
            if (index < 0 || index >= optionCount) {
                return;
            }
            handleResult(elicitation.apply(index));
        });
        return null;
    }

    @Override
    public Void visit(PagedNumberedOptionElicitation<String> elicitation) {
        int optionCount = Math.min(elicitation.getOptions().size(), Emojis.ByNumber.size() - 1);
        boolean hasPrev = elicitation.getPreviousPageCallback() != null;
        boolean hasNext = elicitation.getNextPageCallback() != null;
        if (optionCount == 0 && !hasPrev && !hasNext) {
            return null;
        }
        for (int i = 0; i < optionCount; i++) {
            message.addReaction(Emojis.ByNumber.get(i + 1)).queue();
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
            ElicitationResult<String> result;
            if (hasPrev && emoji.equals(Emojis.LEFT)) {
                result = elicitation.apply(elicitation.getPreviousPageIndex());
            } else if (hasNext && emoji.equals(Emojis.RIGHT)) {
                result = elicitation.apply(elicitation.getNextPageIndex());
            } else {
                int index = Emojis.ByNumber.indexOf(emoji) - 1;
                if (index < 0 || index >= optionCount) {
                    return;
                }
                result = elicitation.apply(index);
            }
            handleResult(result);
        });
        return null;
    }

    private void handleResult(ElicitationResult<String> result) {
        if (result == null) {
            return;
        }
        commandExecutor.removeReactionCallback(message.getIdLong());
        String response = result.getValue();
        Runnable loadNext = () -> {
            if (!result.isFinal() && result instanceof ElicitationIntermediate<String> intermediate
                    && intermediate.getNextElicitation() != null) {
                intermediate.getNextElicitation().accept(this);
            }
        };
        try {
            message.editMessage(response).queue();
            message.clearReactions().queue(v -> loadNext.run(), e -> loadNext.run());
        } catch (PermissionException e) {
            message.reply(String.join("\n\n", response, INSUFFICIENT_PERMISSION_STRING))
                    .setSuppressEmbeds(true).queue();
            loadNext.run();
        }
    }
}

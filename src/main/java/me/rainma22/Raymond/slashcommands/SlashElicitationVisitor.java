package me.rainma22.Raymond.slashcommands;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import me.rainma22.Raymond.Utils.Emojis;
import me.rainma22.Raymond.commands.CommandExecutor;
import me.rainma22.Raymond.elicitation.BinaryElicitation;
import me.rainma22.Raymond.elicitation.ElicitationIntermediate;
import me.rainma22.Raymond.elicitation.ElicitationResult;
import me.rainma22.Raymond.elicitation.ElicitationVisitor;
import me.rainma22.Raymond.elicitation.NumberedOptionElicitation;
import me.rainma22.Raymond.elicitation.PagedNumberedOptionElicitation;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;

/**
 * {@link ElicitationVisitor} for slash command replies using Discord buttons.
 */
public class SlashElicitationVisitor implements ElicitationVisitor<String, Void> {
    private final CommandExecutor commandExecutor;
    private final InteractionHook hook;
    private final Member member;
    private final String initialMessage;

    public SlashElicitationVisitor(
            CommandExecutor commandExecutor,
            InteractionHook hook,
            Member member,
            String initialMessage) {
        this.commandExecutor = commandExecutor;
        this.hook = hook;
        this.member = member;
        this.initialMessage = initialMessage;
    }

    @Override
    public Void visit(BinaryElicitation<String> elicitation) {
        String token = UUID.randomUUID().toString();
        String yesId = token + ":yes";
        String noId = token + ":no";
        List<String> allIds = List.of(yesId, noId);

        commandExecutor.addButtonCallback(yesId, event ->
                handleButtonClick(event, allIds, elicitation.apply(true)));
        commandExecutor.addButtonCallback(noId, event ->
                handleButtonClick(event, allIds, elicitation.apply(false)));

        ActionRow row = ActionRow.of(
                Button.success(yesId, "Yes").withEmoji(Emojis.CHECK),
                Button.danger(noId, "No").withEmoji(Emojis.CANCEL));
        hook.editOriginal(initialMessage).setComponents(row).queue();
        return null;
    }

    @Override
    public Void visit(NumberedOptionElicitation<String> elicitation) {
        int optionCount = Math.min(elicitation.getOptions().size(), 5);
        if (optionCount == 0) {
            hook.editOriginal(initialMessage).setComponents().queue();
            return null;
        }
        String token = UUID.randomUUID().toString();
        List<String> allIds = new ArrayList<>();
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < optionCount; i++) {
            int index = i;
            String id = token + ":opt:" + i;
            allIds.add(id);
            buttons.add(Button.primary(id, String.valueOf(i + 1)).withEmoji(Emojis.ByNumber.get(i + 1)));
            commandExecutor.addButtonCallback(id, event ->
                    handleButtonClick(event, allIds, elicitation.apply(index)));
        }
        hook.editOriginal(initialMessage).setComponents(ActionRow.of(buttons)).queue();
        return null;
    }

    @Override
    public Void visit(PagedNumberedOptionElicitation<String> elicitation) {
        int optionCount = Math.min(elicitation.getOptions().size(), 5);
        boolean hasPrev = elicitation.getPreviousPageCallback() != null;
        boolean hasNext = elicitation.getNextPageCallback() != null;
        if (optionCount == 0 && !hasPrev && !hasNext) {
            hook.editOriginal(initialMessage).setComponents().queue();
            return null;
        }
        String token = UUID.randomUUID().toString();
        List<String> allIds = new ArrayList<>();
        List<ActionRow> rows = new ArrayList<>();

        if (optionCount > 0) {
            List<Button> optionButtons = new ArrayList<>();
            for (int i = 0; i < optionCount; i++) {
                int index = i;
                String id = token + ":opt:" + i;
                allIds.add(id);
                optionButtons.add(Button.primary(id, String.valueOf(i + 1)).withEmoji(Emojis.ByNumber.get(i + 1)));
                commandExecutor.addButtonCallback(id, event ->
                        handleButtonClick(event, allIds, elicitation.apply(index)));
            }
            rows.add(ActionRow.of(optionButtons));
        }

        List<Button> navButtons = new ArrayList<>();
        if (hasPrev) {
            String prevId = token + ":prev";
            allIds.add(prevId);
            navButtons.add(Button.secondary(prevId, "Prev").withEmoji(Emojis.LEFT));
            commandExecutor.addButtonCallback(prevId, event ->
                    handleButtonClick(event, allIds, elicitation.apply(elicitation.getPreviousPageIndex())));
        }
        if (hasNext) {
            String nextId = token + ":next";
            allIds.add(nextId);
            navButtons.add(Button.secondary(nextId, "Next").withEmoji(Emojis.RIGHT));
            commandExecutor.addButtonCallback(nextId, event ->
                    handleButtonClick(event, allIds, elicitation.apply(elicitation.getNextPageIndex())));
        }
        if (!navButtons.isEmpty()) {
            rows.add(ActionRow.of(navButtons));
        }

        hook.editOriginal(initialMessage).setComponents(rows).queue();
        return null;
    }

    private void handleButtonClick(
            ButtonInteractionEvent event, List<String> allIds, ElicitationResult<String> result) {
        if (member != null && !member.equals(event.getMember())) {
            event.reply("Only the user who ran this command can interact with it.").setEphemeral(true).queue();
            return;
        }
        for (String id : allIds) {
            commandExecutor.removeButtonCallback(id);
        }
        if (result == null) {
            event.editMessage(initialMessage).setComponents().queue();
            return;
        }
        String response = result.getValue();
        if (!result.isFinal() && result instanceof ElicitationIntermediate<String> intermediate
                && intermediate.getNextElicitation() != null) {
            event.deferEdit().queue(ignored ->
                    intermediate.getNextElicitation().accept(
                            new SlashElicitationVisitor(commandExecutor, hook, member, response)));
        } else {
            event.editMessage(response).setComponents().queue();
        }
    }
}

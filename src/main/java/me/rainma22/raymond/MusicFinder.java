package me.rainma22.raymond;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.StringJoiner;
import java.util.function.Supplier;

import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.InfoItem.InfoType;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeSearchExtractor;

import me.rainma22.raymond.commands.CommandExecutor;
import me.rainma22.raymond.debug.Debugger;
import me.rainma22.raymond.elicitation.ElicitationFinalResult;
import me.rainma22.raymond.elicitation.ElicitationIntermediate;
import me.rainma22.raymond.elicitation.ElicitationResult;
import me.rainma22.raymond.elicitation.PagedNumberedOptionElicitation;
import me.rainma22.raymond.extraction.SongOrPlaylist;
import me.rainma22.raymond.extraction.YTURLParser;
import me.rainma22.raymond.extraction.YTURLValidator;
import me.rainma22.raymond.helper.ToolResponse;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;

public class MusicFinder {
    private static final Debugger debug = Debugger.getInstance();
    private final int PAGE_SIZE = 5;
    private final CommandExecutor executor;

    public MusicFinder(CommandExecutor executor) {
        this.executor = executor;
    }

    public ToolResponse<Integer> search(Guild guild, Member member, TextChannel msgChannel, String query) {
        return search(guild, member, msgChannel, query, 0);
    }

    public ToolResponse<Integer> search(
            Guild guild, Member member, TextChannel msgChannel, String query, int skipNSongs) {
        return searchPage(guild, member, msgChannel, query, Math.max(0, skipNSongs));
    }

    private ToolResponse<Integer> searchPage(
            Guild guild, Member member, TextChannel msgChannel, String query, int skipNResults) {
        List<SongOrPlaylist> results = findMusicAtOffset(guild, query, skipNResults);
        if (results.isEmpty()) {
            return new ToolResponse<>("No results found for: " + query);
        }
        StringJoiner joiner = new StringJoiner("\n");
        joiner.add("## Search results for `" + query + "` (starting at item #" + (skipNResults + 1) + "):");
        List<Supplier<ElicitationResult<String>>> options = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            SongOrPlaylist item = results.get(i);
            joiner.add((i + 1) + ". " + item);
            URL itemUrl = item.song != null ? item.song.url() : item.playlist.url();
            options.add(() -> new ElicitationFinalResult<>(
                    executor.getMusicPlayer().play(guild, member, msgChannel, itemUrl.toString()).getResponse()));
        }
        Supplier<ElicitationResult<String>> prevCallback = skipNResults >= PAGE_SIZE
                ? () -> {
                    ToolResponse<Integer> prev = searchPage(guild, member, msgChannel, query, skipNResults - PAGE_SIZE);
                    return new ElicitationIntermediate<>(prev.getResponse(), prev.getElicitation());
                }
                : null;
        Supplier<ElicitationResult<String>> nextCallback = results.size() == PAGE_SIZE
                ? () -> {
                    ToolResponse<Integer> next = searchPage(guild, member, msgChannel, query, skipNResults + PAGE_SIZE);
                    return new ElicitationIntermediate<>(next.getResponse(), next.getElicitation());
                }
                : null;
        return new ToolResponse<>(
                joiner.toString(),
                new PagedNumberedOptionElicitation<>(options, prevCallback, nextCallback));
    }

    private List<SongOrPlaylist> findMusicAtOffset(Guild guild, String query, int skipNResults) {
        try {
            var service = ServiceList.YouTube;
            var extractor = (YoutubeSearchExtractor) service.getSearchExtractor(query);
            extractor.fetchPage();
            var searchRes = extractor.getInitialPage();
            Page page = null;
            List<SongOrPlaylist> results = new ArrayList<>();
            do {
                if (page != null) {
                    searchRes = extractor.getPage(page);
                }
                var items = searchRes.getItems().iterator();
                while (items.hasNext() && results.size() < PAGE_SIZE) {
                    var item = items.next();
                    var type = item.getInfoType();
                    if (InfoType.CHANNEL.equals(type) || InfoType.COMMENT.equals(type)) {
                        continue;
                    }
                    if (skipNResults > 0) {
                        skipNResults--;
                        continue;
                    } else if (results.size() < PAGE_SIZE) {
                        try {
                            URL url = URI.create(item.getUrl()).toURL();
                            var parsed = YTURLParser.parseYTURL(url).orElseThrow();
                            var songOrPl = YTURLValidator.getValidated(parsed).orElseThrow();
                            results.add(songOrPl);
                        } catch (IllegalArgumentException | NoSuchElementException e) {
                            debug.error(e);
                            continue;
                        }
                    }
                }
            } while ((page = searchRes.getNextPage()) != null && results.size() < PAGE_SIZE);
            return results;
        } catch (ExtractionException | IOException e) {
            String failure = "Failed to query: " + query;
            debug.error(failure, e);
            return List.of();
        }
    }

}

package me.rainma22.Raymond;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.InfoItem.InfoType;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeSearchExtractor;

import me.rainma22.Raymond.Debug.Debugger;
import me.rainma22.Raymond.commands.CommandExecutor;
import me.rainma22.Raymond.extraction.SongOrPlaylist;
import me.rainma22.Raymond.extraction.YTURLParser;
import me.rainma22.Raymond.extraction.YTURLUtils;
import me.rainma22.Raymond.extraction.YTURLValidator;
import me.rainma22.Raymond.helper.GuildQuery;
import me.rainma22.Raymond.helper.SkipCondition;
import net.dv8tion.jda.api.entities.Guild;

public class MusicFinder {
    private static final Debugger debug = Debugger.getInstance();
    private final int PAGE_SIZE = 5;
    private final CommandExecutor executor;

    public MusicFinder(CommandExecutor executor) {
        this.executor = executor;
    }

    public List<SongOrPlaylist> findMusic(Guild guild, String query){
        return findMusic(guild, query, false);
    }

    public List<SongOrPlaylist> findMusic(Guild guild, String query, boolean refreshPagination) {
        try {
            var service = ServiceList.YouTube;
            var extractor = (YoutubeSearchExtractor) service.getSearchExtractor(query);
            var guildQuery = new GuildQuery(guild.getIdLong(), query);
            extractor.fetchPage();
            var searchRes = extractor.getInitialPage();
            SkipCondition cond = new SkipCondition(0, List.of());
            if (!refreshPagination) {
                cond = executor.getQueryPagination(guildQuery);
                if (cond == null)
                    cond = new SkipCondition(0, List.of());
            }
            int skipNResults = cond.skipNSongs;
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
                            if (cond.skipSongs.stream().anyMatch(x -> YTURLUtils.same(x.url(), url)))
                                continue;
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
            if (results.size() < PAGE_SIZE && executor.getQueryPagination(guildQuery) != null) {
                executor.removeQueryPagination(guildQuery);
            } else {
                executor.addQueryPagination(guildQuery,
                        new SkipCondition(cond.skipNSongs + PAGE_SIZE, cond.skipSongs));
            }
            return results;
        } catch (ExtractionException | IOException e) {
            String failure = "Failed to query: " + query;
            debug.error(failure, e);
            return List.of();
        }
    }

}

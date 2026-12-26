package me.rainma22.raymond;

import net.dv8tion.jda.api.audio.AudioSendHandler;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.managers.AudioManager;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.concurrent.ConcurrentException;
import org.apache.commons.lang3.concurrent.LazyInitializer;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor;
import org.schabi.newpipe.extractor.stream.AudioStream;

import java.io.IOException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.Comparator;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Function;

import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.stream.Stream;
import org.schabi.newpipe.extractor.stream.StreamExtractor;

import me.rainma22.raymond.dataprovider.ProviderInstance;
import me.rainma22.raymond.dataprovider.ffmpeginstance.CachedOggOpusFFmpegInstance;
import me.rainma22.raymond.debug.Debugger;
import me.rainma22.raymond.extraction.Song;
import me.rainma22.raymond.options.GlobalOptions;
import me.rainma22.raymond.utils.RetryUtils;

public class QueuedMusicHandler implements AudioSendHandler {

    private static final int SAMPLE_SIZE = 3840;
    private static final String NEXT_SONG_MSG = "Song Done, loading next song: %s";
    private static final String NO_MORE_SONG_MSG = "No More Song in Queue";
    private static final String QUEUE_CLEARED_MSG = "Queue has been cleared.";
    private static final String SONG_ERR = "Encountered an Exception while loading song: %s";
    private static final String NEXT_SONG_ERR = "Encountered an Exception while loading next song: %s";
    private static final String NO_STREAM_FOUND_ERR = "Unable to find audio stream for: %s";
    private static final String STOPPED_MSG = "Bot Stopped, Bye-bye!";

    private String preferredEncoding;
    private final LinkedBlockingQueue<Song> songQueue;
    public Queue<Song> getSongQueue() {
        Queue<Song> res = new LinkedBlockingQueue<>();
        songQueue.forEach(res::add);
        return res;
    }

    private LazyInitializer<StreamingService> serviceInitializer = new LazyInitializer<>() {
        @Override
        public StreamingService get() throws ConcurrentException {
            try {
                return NewPipe.getService("YouTube");
            } catch (ExtractionException e) {
                throw new ConcurrentException(e);
            }
        }
    };
    private final AudioManager manager;
    private final VoiceChannel voiceChannel;
    private final TextChannel originChannel;
    private Debugger debug;
    private ProviderInstance providerInstance;
    private GlobalOptions globals;
    private float volume = 1f;
    private byte[] nextData;
    private Double preferredBitrate;

    public QueuedMusicHandler(AudioManager manager, VoiceChannel voiceChannel, TextChannel originChannel) {
        super();
        songQueue = new LinkedBlockingQueue<>();
        this.originChannel = originChannel;
        this.manager = manager;
        globals = GlobalOptions.getGlobalOptions();
        preferredEncoding = globals.getPreferredEncodingIn();
        preferredBitrate = globals.getPreferredInBitrate_kbs();
        manager.setSendingHandler(this);
        debug = Debugger.getInstance();
        this.voiceChannel = voiceChannel;
    }

    private void clearQueue() {
        songQueue.clear();
        originChannel.sendMessage(QUEUE_CLEARED_MSG).queue();
    }

    private void clearProvider() {
        if (providerInstance != null) {
            providerInstance.cleanup();
        }
        providerInstance = null;
    }

    private Optional<AudioStream> tryFindAudioStream(StreamExtractor extractor)
            throws IOException, ExtractionException {
        var astreams = extractor.getAudioStreams();
        Function<AudioStream, Double> valueof = (as) -> Math.abs(as.getAverageBitrate() - preferredBitrate);
        if (astreams.isEmpty())
            return Optional.empty();
        return astreams.stream()
                .peek(stream -> {
                    debug.log(stream.getCodec());
                })
                .filter((as) -> as.getCodec().equals(preferredEncoding))
                .min(Comparator.comparingDouble(valueof::apply));
    }

    private void loadSong(Song song) throws ExtractionException, IOException {
        clearProvider();
        if (song == null || song.url() == null) {
            return;
        }
        URL url = song.url();
        manager.openAudioConnection(voiceChannel);
        RetryUtils.RetryingTask loadAudio = () -> {
            try {
                var service = serviceInitializer.get();
                YoutubeStreamExtractor extractor = (YoutubeStreamExtractor) service.getStreamExtractor(url.toString());
                extractor.fetchPage();

                Stream stream = tryFindAudioStream(extractor).orElse(null);
                if (stream == null) {
                    Debugger.getInstance().log("Unable to find" + preferredEncoding
                            + " Audio stream, trying to fall back to video stream");
                    var vstreams = extractor.getVideoStreams();
                    if (vstreams == null || vstreams.isEmpty()) {
                        String msg = "No stream available!";
                        throw new IOException(msg);
                    } else {
                        stream = vstreams.getFirst();
                    }
                }
                String contentURL = stream.getContent();
                String query = url.getQuery();
                int startTime = 0;
                for (String param : query.split("&")) {
                    if (param.startsWith("t=")) {
                        try {
                            startTime = Integer.parseInt(param.substring(2));
                        } catch (NumberFormatException formatException) {
                            Debugger.getInstance().log("bad time format: " + param);
                        }
                    }
                }
                providerInstance = new CachedOggOpusFFmpegInstance(contentURL, startTime);
                providerInstance.setVolume(volume);
                // FFMpeg convert to stereo, 48k sample rate, 16bit Big endian PCM audio and
                // pipe back?
                return true;
            } catch (IOException | ExtractionException | ConcurrentException e) {
                return false;
            }
        };
        if (!loadAudio.isSuccess()) {
            throw new IOException(String.format(NO_STREAM_FOUND_ERR, song));
        }
    }

    public void seekCurrentMusic(float second) {
        if (providerInstance != null) {
            providerInstance.seek(second);
        }
    }

    /**
     * Queues the Song and returns its position on queue note: returns 0 if song
     * would be played immediately
     *
     */
    public int queueSong(Song song) throws ExtractionException, IOException {
        int position = songQueue.size();
        songQueue.add(song);
        if (position == 0) {
            try {
                loadSong(song);
            } catch (ExtractionException | IOException e) {
                songQueue.poll();
                throw e;
            }
        }
        return position;
    }

    /**
     * removes the current song from queue and start playing the next song
     *
     * @return the current Song playing if valid, else return null
     */
    public Song loadNextSong() {
        songQueue.poll(); // remove playing song from queue
        Song nextSong = songQueue.peek();
        try {
            loadSong(nextSong);
            if (songQueue.isEmpty()) {
                originChannel.sendMessage(NO_MORE_SONG_MSG).queue();
            } else {
                originChannel.sendMessage(String.format(NEXT_SONG_MSG, nextSong)).queue();
            }
        } catch (Exception e) {
            originChannel.sendMessage(
                    String.format(NEXT_SONG_ERR, e.getMessage())).queue();
            Debugger.getInstance().log(StringUtils.join(e.getStackTrace()));
        }
        return nextSong;
    }

    public void stop() {
        clearQueue();
        clearProvider();
        manager.closeAudioConnection();
        originChannel.sendMessage(STOPPED_MSG).queue();
    }

    @Override
    public boolean canProvide() {
        if (providerInstance == null) {
            return false;
        }
        try {
            nextData = providerInstance.provide(SAMPLE_SIZE);
            if (nextData.length != 0) {
                return true;
            }
            loadNextSong();
            return canProvide(); // refresh to see if song can be provided
        } catch (Exception e) {
            originChannel.sendMessage(
                    String.format(SONG_ERR, StringUtils.join(e.getStackTrace(), "\n"))).queue();
            return false;
        }
    }

    @Override
    public ByteBuffer provide20MsAudio() {
        // 0.02 second
        // 48000 samples/channel/seconds * 0.02 seconds/20 ms = 960 samples/20ms
        // * 2 bytes/sample * 2 channel = 3840 bytes/2 channel/20ms
        return ByteBuffer.wrap(nextData);
    }

    @Override
    public boolean isOpus() {
        return providerInstance != null && providerInstance.isOpus;
    }

    public void setVolume(float volume) {
        this.volume = volume;
        if (providerInstance == null) {
            return;
        }
        providerInstance.setVolume(volume);
    }
}

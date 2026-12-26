package me.rainma22.raymond.dataprovider.ffmpeginstance;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import me.rainma22.raymond.dataprovider.OggOpusProviderInstance;

/**
 * {@link OggOpusProviderInstance} backed by FFmpeg converting the source audio to
 * Ogg Opus with 20 ms frames while preserving the source's channel count and sample rate.
 */
public class OggOpusFFmpegInstance extends OggOpusProviderInstance {
    // Omit -ac and -ar so FFmpeg preserves the source's channel count and input sample rate.
    private static final List<String> OUTPARAM_FOR_FFMPEG = List.of(
            "-f", "ogg",
            "-codec:a", "libopus",
            "-frame_duration", "20",
            "-xerror",
            "pipe:1");
    private static final String SKIP_SEC = "-ss";
    private static final String VOLUME_OPTION = "volume=";
    private static final String AUDIO_FILTER = "-filter:a";

    private float volume = 1f;
    private int currFrame = 0;
    private Process ffmpegProcess = null;
    protected String inPath;

    public OggOpusFFmpegInstance(String inPath) {
        this.inPath = inPath;
        startProcess(0f, false);
    }

    private void startProcess(float second, boolean useSeek) {
        ArrayList<String> cmds = new ArrayList<>();
        cmds.add(FFmpegInstance.ffmpegPath);
        cmds.addAll(List.of("-i", inPath));
        cmds.addAll(List.of(AUDIO_FILTER, VOLUME_OPTION + volume));
        if (useSeek) {
            cmds.addAll(List.of(SKIP_SEC, Float.toString(second)));
        }
        cmds.addAll(OUTPARAM_FOR_FFMPEG);

        ProcessBuilder processBuilder = new ProcessBuilder(cmds);
        processBuilder.redirectError(ProcessBuilder.Redirect.INHERIT);
        try {
            if (ffmpegProcess != null) {
                ffmpegProcess.destroy();
            }
            ffmpegProcess = processBuilder.start();
            initParser(ffmpegProcess.getInputStream());
        } catch (IOException exception) {
            System.err.println("Encountered an Exception!");
            exception.printStackTrace(System.err);
            System.err.println("Exiting...");
            System.exit(-1);
        }
    }

    @Override
    public void seek(float second) {
        currFrame = Math.round(second * FRAMES_PER_SECOND);
        startProcess(second, true);
    }

    @Override
    public void setVolume(float volume) {
        this.volume = volume;
        seek((float) currFrame / FRAMES_PER_SECOND);
    }

    @Override
    public boolean isInterrupted() {
        return ffmpegProcess != null && !ffmpegProcess.isAlive() && ffmpegProcess.exitValue() != 0;
    }

    @Override
    public byte[] provide(int length) throws IOException {
        byte[] packet = super.provide(length);
        if (packet.length > 0) {
            currFrame++;
        }
        return packet;
    }

    @Override
    public void cleanup() {
        super.cleanup();
        if (ffmpegProcess != null) {
            ffmpegProcess.destroy();
        }
    }
}

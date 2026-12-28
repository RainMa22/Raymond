package me.rainma22.raymond;

import club.minnced.discord.jdave.interop.JDaveSessionFactory;
import me.rainma22.raymond.dataprovider.ffmpeginstance.FFmpegInstance;
import me.rainma22.raymond.options.GlobalOptions;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.audio.AudioModuleConfig;
import net.dv8tion.jda.api.requests.GatewayIntent;

import java.util.concurrent.atomic.AtomicReference;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.localization.Localization;

public class Main {

        private static String BOT_TOKEN;
        private static AtomicReference<JDA> jdaInstance = new AtomicReference<>();

        private static void startJDA() {
                JDA api = JDABuilder.createDefault(BOT_TOKEN)
                                // .enableIntents(GatewayIntent.MESSAGE_CONTENT)
                                .enableIntents(GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MESSAGE_REACTIONS,
                                                GatewayIntent.GUILD_MESSAGE_TYPING, GatewayIntent.GUILD_MESSAGE_POLLS)
                                .setAudioModuleConfig(
                                                new AudioModuleConfig()
                                                                .withDaveSessionFactory(new JDaveSessionFactory())
                                // not importing so many Native Libraries... yet.
                                // .withAudioSendFactory(new NativeAudioSendFactory())
                                )
                                .addEventListeners(new MusicBot())
                                .build();

                jdaInstance.set(api);
                System.gc();
        }

        public static void main(String[] arguments) throws Exception {
                GlobalOptions globalOptions = GlobalOptions.getGlobalOptions();
                BOT_TOKEN = globalOptions.getAPIKey();
                if (BOT_TOKEN.isEmpty()) {
                        System.err.printf("\nAPI KEY not set! Please specify it in: %s!\n",
                                        GlobalOptions.OPTION_PATH.toAbsolutePath());
                        System.exit(-1);
                }
                NewPipe.init(new DownloaderImpl(), new Localization("CA", "en"));
                // load settings
                FFmpegInstance.setFfmpegPath(
                                globalOptions.getFFmpegPath());

                globalOptions.save();
                startJDA();
        }

}

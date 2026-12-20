package me.rainma22.Raymond.dataprovider;

import java.io.IOException;
import java.io.InputStream;
import me.rainma22.Raymond.io.OpusPacketParser;
import me.rainma22.Raymond.ogg.opus.OpusPacket;

public abstract class OggOpusProviderInstance extends ProviderInstance {
    protected OpusPacketParser opusParser;

    protected OggOpusProviderInstance() {
        super(true);
    }

    protected void initParser(InputStream stream) {
        if (opusParser != null) {
            try {
                opusParser.close();
            } catch (IOException ex) {
            }
        }
        this.inputStream = stream;
        this.opusParser = new OpusPacketParser(stream);
    }

    @Override
    public byte[] provide(int length) throws IOException {
        if (opusParser == null) {
            return new byte[0];
        }
        OpusPacket packet = opusParser.readAudioPacket();
        return packet == null ? new byte[0] : packet.data();
    }

    @Override
    public void cleanup() {
        if (opusParser != null) {
            try {
                opusParser.close();
            } catch (IOException ex) {
            }
            opusParser = null;
        }
        super.cleanup();
    }
}

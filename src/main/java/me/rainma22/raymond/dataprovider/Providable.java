package me.rainma22.raymond.dataprovider;

import java.io.IOException;

public interface Providable {
    byte[] provide(int length) throws IOException;
}

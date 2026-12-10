package com.edifabric.nativex12;

import java.io.IOException;

/** Receives each block of {@link EdiFabricX12#parseStream(byte[], BlockHandler, ParseMode, String)}'s output. */
@FunctionalInterface
public interface BlockHandler {
    void accept(byte[] block) throws IOException;
}

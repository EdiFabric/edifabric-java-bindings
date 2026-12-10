package com.edifabric.nativex12;

/** What a streaming parse wrote. */
public final class ParseStreamResult {
    private final long length;
    private final long offset;

    public ParseStreamResult(long length, long offset) {
        this.length = length;
        this.offset = offset;
    }

    /** The total bytes written. */
    public long getLength() {
        return length;
    }

    /** Where the validation and acknowledgment section starts; 0 in mode 1. */
    public long getOffset() {
        return offset;
    }
}

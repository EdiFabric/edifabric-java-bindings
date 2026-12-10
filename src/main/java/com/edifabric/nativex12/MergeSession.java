package com.edifabric.nativex12;

import com.sun.jna.ptr.IntByReference;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * A merge opened with {@link EdiFabricX12#openMerge(String)} or {@link EdiFabricX12#openMergeWithModels(String, String)}.
 * Iterate it for the X12 segments.
 */
public final class MergeSession extends EdiFabricSession implements Iterable<byte[]> {
    MergeSession(long handle) {
        super(handle);
    }

    /** The next segment, or null at the end. */
    public byte[] next() {
        IntByReference size = new IntByReference(0);
        EdiFabricX12.check(EdiFabricX12.nativeLibrary().merge_next(getHandle(), size), "merge_next");
        return size.getValue() > 0 ? result(size.getValue()) : null;
    }

    /** Every segment, to the end. */
    @Override
    public Iterator<byte[]> iterator() {
        return new Iterator<byte[]>() {
            private byte[] pending;
            private boolean finished;

            private void advance() {
                if (pending == null && !finished) {
                    pending = MergeSession.this.next();
                    finished = pending == null;
                }
            }

            @Override
            public boolean hasNext() {
                advance();
                return pending != null;
            }

            @Override
            public byte[] next() {
                advance();
                if (pending == null) {
                    throw new NoSuchElementException();
                }
                byte[] segment = pending;
                pending = null;
                return segment;
            }
        };
    }
}

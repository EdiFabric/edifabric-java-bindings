package com.edifabric.nativex12;

import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.IntByReference;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** A split opened with {@link EdiFabricX12#openSplit(String, ParseMode, String)}. Iterate it for the payloads. */
public final class SplitSession extends EdiFabricSession implements Iterable<SplitPart> {
    SplitSession(long handle) {
        super(handle);
    }

    /** Advances one step. The payload is empty on steps without data. */
    public SplitPart next() {
        IntByReference size = new IntByReference(0);
        IntByReference offset = new IntByReference(0);
        ByteByReference last = new ByteByReference((byte) 0);
        EdiFabricX12.check(EdiFabricX12.nativeLibrary().split_next(getHandle(), size, offset, last), "split_next");
        byte[] payload = size.getValue() > 0 ? result(size.getValue()) : new byte[0];
        return new SplitPart(payload, offset.getValue(), last.getValue() != 0);
    }

    /** Every payload, until the last step. */
    @Override
    public Iterator<SplitPart> iterator() {
        return new Iterator<SplitPart>() {
            private SplitPart pending;
            private boolean finished;

            private void advance() {
                while (pending == null && !finished) {
                    SplitPart part = SplitSession.this.next();
                    finished = part.isLast();
                    if (part.getPayload().length > 0) {
                        pending = part;
                    }
                }
            }

            @Override
            public boolean hasNext() {
                advance();
                return pending != null;
            }

            @Override
            public SplitPart next() {
                advance();
                if (pending == null) {
                    throw new NoSuchElementException();
                }
                SplitPart part = pending;
                pending = null;
                return part;
            }
        };
    }
}

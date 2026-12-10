package com.edifabric.nativex12;

/** A split or merge of its own (Native 2.0.0). Use one session from one thread at a time, and close it. */
public abstract class EdiFabricSession implements AutoCloseable {
    private final long handle;
    private boolean closed;

    EdiFabricSession(long handle) {
        this.handle = handle;
    }

    /** The native session handle. */
    public long getHandle() {
        if (closed) {
            throw new IllegalStateException("The session is closed");
        }
        return handle;
    }

    byte[] result(int size) {
        byte[] buffer = new byte[size];
        EdiFabricX12.check(EdiFabricX12.nativeLibrary().session_result(getHandle(), buffer, size), "session_result");
        return buffer;
    }

    /** Releases the session. Closing it again does nothing. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        int rc = EdiFabricX12.nativeLibrary().session_close(handle);
        // clear_cache closes every session, so one already gone isn't an error.
        if (rc != EdiFabricX12.SUCCESS && rc != ErrorCode.SESSION_NOT_FOUND.getValue()) {
            EdiFabricX12.check(rc, "session_close");
        }
    }
}

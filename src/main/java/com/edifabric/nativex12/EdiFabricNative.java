package com.edifabric.nativex12;

import com.sun.jna.Callback;
import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;

/**
 * One-to-one JNA declarations for {@code c-abi-edifabric_x12_tools.h}.
 * Prefer {@link EdiFabricX12} over calling these directly.
 */
interface EdiFabricNative extends Library {

    /* Lifecycle / logging */

    int init_logger(byte[] pathUtf8, int pathLen, int minLevel);

    int shutdown_logger();

    int clear_cache();

    /* Licensing */

    int ensure_token(byte[] serial, int serialLen, int seconds);

    int get_app_version(IntByReference appVersion);

    int get_token(byte[] serial, int serialLen, byte[] output, int outputCapacity, IntByReference outputLength);

    int validate_token(byte[] token, int tokenLen);

    int set_token(byte[] token, int tokenLen);

    int get_token_expiration(LongByReference expirationUtc);

    int set_serial(byte[] serial, int serialLen);

    /* Model map */

    int set_map(byte[] map, int mapLength);

    /* Parse / split / build / merge */

    int parse(
            byte[] input, int inputLength,
            int mode,
            byte[] config, int configLength,
            byte[] output, int outputCapacity,
            IntByReference outputLength, IntByReference outputOffset);

    int start_split(Pointer input, int inputLength, int mode, Pointer config, int configLength);

    int split(int[] resultSize, int[] resultOffset, byte[] last);

    int build(byte[] input, int inputLength, byte[] postfix, byte[] output, int outputCapacity, IntByReference outputLength);

    int start_merge(Pointer input, int inputLength);

    int merge(IntByReference resultSize);

    int get_result(byte[] buffer, int bufferSize);

    /* Models by value (2.0.0) */

    int add_model(byte[] key, int keyLength, byte[] model, int modelLength);

    int remove_model(byte[] key, int keyLength);

    int clear_models();

    int count_models();

    /* Build by the models, streaming parse (2.0.0) */

    int build_with_models(
            byte[] input, int inputLength,
            byte[] postfix,
            byte[] model, int modelLength,
            byte[] output, int outputCapacity, IntByReference outputLength);

    /** parse_stream's write callback: return 0 to go on, anything else to stop the parse. */
    interface WriteCallback extends Callback {
        int invoke(Pointer data, int length, Pointer state);
    }

    int parse_stream(
            byte[] input, int inputLength,
            int mode,
            byte[] config, int configLength,
            WriteCallback write, Pointer state,
            LongByReference outputLength, LongByReference outputOffset);

    /* Sessions (2.0.0) */

    int split_open(byte[] input, int inputLength, int mode, byte[] config, int configLength, LongByReference session);

    int split_next(long session, IntByReference resultSize, IntByReference resultOffset, ByteByReference last);

    int merge_open(byte[] input, int inputLength, LongByReference session);

    int merge_open_with_models(byte[] input, int inputLength, byte[] model, int modelLength, LongByReference session);

    int merge_next(long session, IntByReference resultSize);

    int session_result(long session, byte[] buffer, int bufferSize);

    int session_close(long session);

    /* Error messages */

    Pointer get_error(int errorCode);

    void free_error(Pointer pointer);
}

import com.edifabric.nativex12.EdiFabricException;
import com.edifabric.nativex12.EdiFabricX12;
import com.edifabric.nativex12.ErrorCode;
import com.edifabric.nativex12.MergeSession;
import com.edifabric.nativex12.ParseMode;
import com.edifabric.nativex12.ParseResult;
import com.edifabric.nativex12.ParseStreamResult;
import com.edifabric.nativex12.SplitPart;
import com.edifabric.nativex12.SplitSession;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Checks that the release jar loads the library it bundles, and calls every 2.0.0 function on it. Run it from a
 * folder with no copy of the library, with the jar and JNA on the classpath:
 * {@code java -cp <jar><sep><jna.jar> scripts/SmokeTest.java}
 *
 * <p>EDIFABRIC_SAMPLES is the repository folder with map/model837P.json and edi/837p.txt. Uses the demo serial
 * unless EDIFABRIC_SERIAL is set: one token and a few parses, inside its daily quota.
 */
public class SmokeTest {
    public static void main(String[] args) throws Exception {
        EdiFabricX12.loadLibrary();
        String loaded = EdiFabricX12.getResolvedLibraryPath();
        System.out.println("loaded " + loaded);
        if (!loaded.contains("edifabric-x12")) {
            throw new IllegalStateException("Expected the library extracted from the jar, got " + loaded);
        }
        int version = EdiFabricX12.getAppVersion();
        System.out.println("getAppVersion -> " + version);
        expect(version >= 200, "ediFabric Native 2.0.0 or later");

        // The license check uses OpenSSL on Linux, which loading alone doesn't.
        String serial = System.getenv("EDIFABRIC_SERIAL");
        EdiFabricX12.ensureToken(serial == null || serial.isEmpty() ? "bd96a836feca45cb91c86ee65d281f52" : serial, 3600);
        System.out.println("ensureToken -> ok");

        String samples = System.getenv("EDIFABRIC_SAMPLES");
        if (samples == null || samples.isEmpty()) {
            throw new IllegalStateException("Set EDIFABRIC_SAMPLES to the folder with map/ and edi/.");
        }

        // Models by value: the sample model, so nothing is downloaded.
        EdiFabricX12.addModel(Files.readAllBytes(Paths.get(samples, "map", "model837P.json")));
        expect(EdiFabricX12.countModels() > 0, "addModel, countModels");
        byte[] edi = Files.readAllBytes(Paths.get(samples, "edi", "837p.txt"));
        String ediText = new String(edi, StandardCharsets.UTF_8);

        // Typed numbers, then buildWithModels back to the same EDI.
        String typed = "{\"json\":{\"typed_numbers\":true}}";
        ParseResult parsed = EdiFabricX12.parse(edi, ParseMode.JSON_VALIDATE, typed.getBytes(StandardCharsets.UTF_8), 0);
        byte[] output = parsed.getOutput().getBytes(StandardCharsets.UTF_8);
        String transactions = new String(output, 0, parsed.getOffset(), StandardCharsets.UTF_8);
        expect(transactions.replace(" ", "").contains("\"TotalClaimChargeAmount_02\":100,"), "parse with typed numbers");
        String rebuilt = EdiFabricX12.buildWithModels(transactions, "\n");
        expect(clean(rebuilt).equals(clean(ediText)), "buildWithModels round trip");

        // parseStream gives the same output as parse; an exception in the stream stops it and is thrown again.
        ByteArrayOutputStream streamed = new ByteArrayOutputStream();
        ParseStreamResult result = EdiFabricX12.parseStream(edi, streamed, ParseMode.JSON_VALIDATE, typed);
        expect(java.util.Arrays.equals(streamed.toByteArray(), output) && result.getLength() == output.length,
                "parseStream == parse");
        try {
            EdiFabricX12.parseStream(edi, block -> { throw new IOException("disk full"); }, ParseMode.JSON, null);
            throw new IllegalStateException("FAILED: parseStream didn't throw the handler's exception");
        } catch (IOException expected) {
            expect("disk full".equals(expected.getMessage()), "parseStream throws the handler's exception");
        }

        // Two split sessions on two threads at once.
        String splitConfig = "{\"split\":{\"segment_id\":\"LX\",\"segment_depth\":6,\"loop_id\":\"2400\"}}";
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = pool.submit(() -> countParts(edi, splitConfig));
            Future<Integer> second = pool.submit(() -> countParts(edi, splitConfig));
            int a = first.get();
            int b = second.get();
            expect(a > 0 && a == b, "two split sessions at once (" + a + ", " + b + ")");
        } finally {
            pool.shutdown();
        }

        // A merge by the models gives the segments buildWithModels gives.
        MergeSession merge = EdiFabricX12.openMergeWithModels(transactions);
        ByteArrayOutputStream merged = new ByteArrayOutputStream();
        for (byte[] segment : merge) {
            merged.write(segment);
        }
        merge.close();
        expect(new String(merged.toByteArray(), StandardCharsets.UTF_8).equals(EdiFabricX12.buildWithModels(transactions)),
                "openMergeWithModels");
        try {
            merge.next();
            throw new IllegalStateException("FAILED: a closed session was used");
        } catch (IllegalStateException expected) {
            expect(expected.getMessage().contains("closed"), "a closed session can't be used");
        }

        EdiFabricX12.clearModels();
        expect(EdiFabricX12.countModels() == 0, "clearModels");
        try {
            EdiFabricX12.removeModel("837");
            throw new IllegalStateException("FAILED: removeModel of a key never added");
        } catch (EdiFabricException expected) {
            expect(expected.getCode() == ErrorCode.MODEL_NOT_FOUND.getValue(), "removeModel of a key never added -> 642");
        }
        System.out.println("smoke test passed");
    }

    private static int countParts(byte[] edi, String config) {
        int count = 0;
        try (SplitSession session = EdiFabricX12.openSplit(edi, ParseMode.JSON, config)) {
            for (SplitPart part : session) {
                count++;
            }
        }
        return count;
    }

    private static String clean(String text) {
        return text.replace("\r", "").trim();
    }

    private static void expect(boolean condition, String what) {
        if (!condition) {
            throw new IllegalStateException("FAILED: " + what);
        }
        System.out.println("ok: " + what);
    }
}

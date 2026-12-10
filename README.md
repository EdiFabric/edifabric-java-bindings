# ediFabric Native: X12 and HIPAA EDI parser for Java

Parse, validate and generate **X12 EDI** and **HIPAA 5010** files in Java: convert X12 to JSON and JSON back to X12, validate 837 claims, 835 remittances, 834 enrollments, 270/271 eligibility, 850 purchase orders, 856 ship notices and 810 invoices, and generate 999 and 997 acknowledgments. Install `com.edifabric:edifabric-x12-native` from Maven Central. It runs without an account on the demo serial key.

**ediFabric Native** is a self-contained, high-performance X12 EDI native shared library. It converts X12 EDI to JSON (and back),
validates transaction sets, and generates acknowledgments — callable from **any
language with a C foreign-function interface** (C, C++, Rust, Go, Python, Node.js,
Java/JNA, .NET, …). No .NET runtime, JVM, or other dependency is required on the
target machine beyond the shared library itself.

Java [JNA](https://github.com/java-native-access/jna) bindings for [ediFabric Native](https://www.edifabric.com/edifabric-native.html).

| File | Purpose |
| --- | --- |
| `src/main/java/com/edifabric/nativex12/EdiFabricX12.java` | high-level API over the C ABI |
| `src/main/java/com/edifabric/nativex12/EdiFabricNative.java` | JNA interface mirroring the C header |
| `src/main/java/com/edifabric/nativex12/example/ExampleAllFunctions.java` | runnable walkthrough of every entry point |
| `c-abi-edifabric_x12_tools.h` | the C header these bindings mirror |
| `PUBLISHING.md` | how the jar is built and published to Maven Central |

## Install

Add the bindings from Maven Central:

```xml
<dependency>
  <groupId>com.edifabric</groupId>
  <artifactId>edifabric-x12-native</artifactId>
  <version>1.2.2</version>
</dependency>
```

Gradle: `implementation("com.edifabric:edifabric-x12-native:1.2.2")`.

The jar bundles the ediFabric Native library for Windows x64, Linux x64 and arm64
(glibc 2.34 or later), and macOS arm64 (12 or later), and brings in JNA. On first use it
copies the library for your platform to `java.io.tmpdir/edifabric-x12/` and loads it
from there. A library you pass to `loadLibrary(path)`, set in `EDIFABRIC_X12_LIB`, or
put in the working directory takes precedence over the bundled one.

## Requirements

- Java 8 or later
- Apache Maven 3.6+
- 64-bit Windows, Linux, or macOS
- The native library for your platform (bundled in the Maven Central jar; download it when you build from a clone):

| Platform | File |
| --- | --- |
| Windows | `edifabric-x12-tools.dll` |
| Linux | `edifabric-x12-tools.so` |
| macOS | `edifabric-x12-tools.dylib` |

1. Evaluate with the demo serial key `bd96a836feca45cb91c86ee65d281f52` without creating an account. It works for ediFabric Native, .NET and Cloud, and has a limited quota. Once it runs out, [sign up free for **Community**](https://www.edifabric.com/pricing.html) to get your own evaluation serial key. Community never expires, requires no credit card, and is for non-production use. The first 14 days after you subscribe have unlimited operations, then the quota is 250 per day. To extend the unlimited period, ask through the [support portal](https://support.edifabric.com/hc/en-us/requests/new) or at [support@edifabric.com](mailto:support@edifabric.com). After signup, retrieve your serial from [Your Account](https://www.edifabric.com/docs/getting-started/your-account.html).
2. [Download the **ediFabric Native** library](https://www.edifabric.com/docs/edifabric-native/download.html).

Plus your **model files** (per transaction set) and a **map file** that tells the
engine where to find them. See [Model map](#model-map) for details.

## Getting started

Use the demo serial key `bd96a836feca45cb91c86ee65d281f52`, which needs no account, or **sign up free for Community** at
[edifabric.com/pricing](https://www.edifabric.com/pricing.html) to get your own evaluation serial key.
Then **download the library** from
[here](https://www.edifabric.com/docs/edifabric-native/download.html).
Put the native library in the repository root, then run the walkthrough with your serial:

```bash
mvn -q exec:java -Dexec.args="--serial bd96a836feca45cb91c86ee65d281f52"
```

It authorizes with your Community (or paid) serial, loads the model map, and calls
every function in the ABI, printing what each one returns.

```
======================================================================
Parse: parse (mode 2, JSON + validation report)
======================================================================
  1754 bytes total, validation starts at offset 1708
  validation -> {"errors":[],"errors_count":0,"data_count":10}
```

Options:

```bash
mvn -q exec:java -Dexec.args="--serial YOUR_SERIAL"   # Community or paid serial (required)
mvn -q exec:java -Dexec.args="--lib /opt/edifabric"    # library file or folder
```

You can also set `EDIFABRIC_SERIAL` instead of passing `--serial`.

The library path is resolved from `--lib`, then `EDIFABRIC_X12_LIB`, then the
working directory and a few levels above the classpath root, and finally the library
bundled in the jar. The serial comes from
`--serial`, then `EDIFABRIC_SERIAL`.

All strings and payloads cross the boundary as **UTF‑8 byte buffers**
(`pointer + length`). Every function returns `0` on success or a non-zero
[error code](#error-codes).

## Usage

Add the `com.edifabric:edifabric-x12-native` dependency (see [Install](#install)), or
copy the sources into your project and add JNA:

```xml
<dependency>
  <groupId>net.java.dev.jna</groupId>
  <artifactId>jna</artifactId>
  <version>5.17.0</version>
</dependency>
```

```java
import com.edifabric.nativex12.EdiFabricX12;
import com.edifabric.nativex12.ParseMode;
import com.edifabric.nativex12.ParseResult;

String serial = "your-serial";   // from your Community or paid plan

EdiFabricX12.loadLibrary();              // or loadLibrary("C:\\libs\\edifabric-x12-tools.dll")
EdiFabricX12.ensureToken(serial, 3600);          // every plan: license the process (see Licensing)
EdiFabricX12.setMap("{\"default\":\"" + serial + "\",\"maps\":{}}");

byte[] edi = Files.readAllBytes(Path.of("837p.txt"));
ParseResult result = EdiFabricX12.parse(new String(edi, StandardCharsets.UTF_8), ParseMode.JSON);
System.out.println(result.getTransactions());
```

### Validation and acknowledgments

`parse` returns a `ParseResult`. In modes 2 and 3, `getOffset()` marks where the
validation and acknowledgment JSON starts inside the output. Use
`getTransactions()` and `getReport()` to split them.

```java
String config = """
    {
      "validate": { "snip_level": 2, "max_errors": 0 },
      "ack": { "gen997": false, "supress_ta1": false }
    }
    """;

ParseResult result = EdiFabricX12.parse(edi, ParseMode.JSON_VALIDATE_ACK, config);
JSONObject report = new JSONObject(result.getReport());
System.out.println(report.getInt("errors_count"));
```

| Mode | Constant | Output |
| --- | --- | --- |
| 1 | `ParseMode.JSON` | transaction-set JSON |
| 2 | `ParseMode.JSON_VALIDATE` | JSON plus a validation report |
| 3 | `ParseMode.JSON_VALIDATE_ACK` | JSON plus validation and a 999/997/TA1 acknowledgment |

### Streaming large interchanges

`iterSplit` streams one transaction set (or repeating loop) at a time with flat
memory use. `segment_id` must be `ST` or the first segment of a repeating loop.

```java
String config = "{\"split\":{\"segment_id\":\"LX\",\"segment_depth\":6,\"loop_id\":\"2400\"}}";

for (SplitPart part : EdiFabricX12.iterSplit(edi, ParseMode.JSON, config)) {
    handle(new String(part.getPayload(), StandardCharsets.UTF_8));
}
```

`iterMerge` streams a full interchange JSON document back out one segment at a time:

```java
try (OutputStream out = Files.newOutputStream(Path.of("out.edi"))) {
    for (byte[] segment : EdiFabricX12.iterMerge(transactions)) {
        out.write(segment);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }
}
```

Both wrap the underlying `startSplit`/`split`/`getResult` and
`startMerge`/`merge`/`getResult` sequences, which you can also drive directly.
There is one of each per process; to split or merge several files at once, use sessions.

### Sessions (Native 2.0.0)

A session is a split or a merge of its own, so any number can be open at once, on different threads. Close
each one when done:

```java
try (SplitSession session = EdiFabricX12.openSplit(edi, ParseMode.JSON, config)) {
    for (SplitPart part : session) {
        handle(new String(part.getPayload(), StandardCharsets.UTF_8));
    }
}

try (MergeSession merge = EdiFabricX12.openMerge(transactions)) {
    for (byte[] segment : merge) {
        out.write(segment);
    }
}
```

`openMergeWithModels` merges by the models, as `buildWithModels` builds.

### Streaming the parse output (Native 2.0.0)

`parse` returns the whole output. `parseStream` writes it to an `OutputStream`, or gives it to a
`BlockHandler`, in blocks as it's made, so a large file's JSON is never held in memory:

```java
try (OutputStream out = Files.newOutputStream(Paths.get("claims.json"))) {
    ParseStreamResult result = EdiFabricX12.parseStream(edi, out, ParseMode.JSON_VALIDATE, null);
}
```

The blocks are written during the call, on the calling thread. An exception thrown by the stream stops the
parse and is thrown again by `parseStream`.

### Models by value (Native 2.0.0)

`addModel` adds a model's JSON as well as, or instead of, the map. A parse or split looks in the models
added first, then in the map:

```java
EdiFabricX12.addModel(Files.readAllBytes(Paths.get("model837P.json")));                  // under each message's keys
EdiFabricX12.addModel(Files.readAllBytes(Paths.get("acme-850.json")), "850:004010:ACME"); // under a key of your own
EdiFabricX12.removeModel("850:004010:ACME");
EdiFabricX12.clearModels();
```

### Building EDI

```java
String ediText = EdiFabricX12.build(transactions, "\r\n");   // null postfix for compact output
```

### Numbers as JSON numbers (Native 2.0.0)

With `{"json": {"typed_numbers": true}}` in the config, `parse` writes the R and Nn elements as JSON
numbers instead of strings; an Nn has its decimals implied, so `16000` in an N2 is `160.00`. Build such JSON
with `buildWithModels`, which builds by the model of each transaction:

```java
String json = EdiFabricX12.parse(edi, ParseMode.JSON, "{\"json\":{\"typed_numbers\":true}}").getOutput();
String x12 = EdiFabricX12.buildWithModels(json, "\r\n");
```

## API reference

Conventions used by every function:

- Returns `int`: `0` = success, non-zero = [error code](#error-codes).
- Inputs are UTF‑8 `byte*` + `int length`.
- Output functions use **grow-and-retry**: if the buffer is too small the call
  returns `1` (`InsufficientCapacity`) and writes the required size into the
  length out-parameter; reallocate and call again. `parse` keeps the output that
  didn't fit, so the second call only copies it: the wrappers ask for the size first.
- Exceptions never cross the boundary.

Every wrapper throws `EdiFabricException` when the native call returns a non-zero
status. Buffer growth (`InsufficientCapacity`) is retried automatically.

| Group | Methods |
| --- | --- |
| Loading | `loadLibrary`, `setLibraryPath`, `getResolvedLibraryPath` |
| Lifecycle | `initLogger`, `shutdownLogger`, `clearCache` |
| Licensing | `ensureToken`, `getAppVersion`, `getToken`, `validateToken`, `setToken`, `getTokenExpiration`, `getTokenExpirationTicks`, `setSerial` |
| Model map | `setMap` |
| Models by value (2.0.0) | `addModel`, `removeModel`, `clearModels`, `countModels` |
| Processing (2.0.0) | `parseStream`, `buildWithModels` |
| Sessions (2.0.0) | `openSplit`, `openMerge`, `openMergeWithModels`, `SplitSession`, `MergeSession` |
| Processing | `parse`, `startSplit`, `split`, `build`, `startMerge`, `merge`, `getResult` |
| Errors | `getError`, `freeError`, `check` |
| Wrappers | `iterSplit`, `iterMerge` |
| Types | `ParseMode`, `LogLevel`, `ErrorCode`, `EdiFabricException`, `ParseResult`, `SplitStep`, `SplitPart`, `EdiFabricX12.Raw` |

`getError` frees the native string for you. Call `freeError` only if you invoke
`EdiFabricX12.Raw.getError` yourself. Builds that do not export `free_error` fall
back to JNA's `Native.free`.

## Licensing

> [!NOTE]
> You can evaluate with the demo serial key `bd96a836feca45cb91c86ee65d281f52`
> without creating an account. It works for ediFabric Native, .NET and Cloud. Once the limited
> quota for this provisional key runs out, an account and a Community subscription are required
> to continue the evaluation.
>
> Sign up free for the [Community plan](https://www.edifabric.com/pricing.html)
> to get your own evaluation serial key. Community never expires, requires no credit
> card, and is for non-production evaluation, learning, and prototyping
> (unlimited operations for the first 14 days after you subscribe, then 250 per day;
> to extend the unlimited period, ask through the [support portal](https://support.edifabric.com/hc/en-us/requests/new)
> or at [support@edifabric.com](mailto:support@edifabric.com)). After signup, copy your serial from
> [Your Account](https://www.edifabric.com/docs/getting-started/your-account.html).
>
> If you hit the Community daily quota, native calls return [error 639](#error-codes);
> upgrade at [edifabric.com/pricing](https://www.edifabric.com/pricing.html) if you
> want to continue.

**Use `ensureToken` on every plan.** Since ediFabric Native 1.2.0 it's the one licensing call for Community, Developer,
Enterprise and Perpetual, in place of `setSerial`. Call it once at startup with your serial and the number of seconds a
token must still be valid, and it keeps the process licensed from then on.

| Plan | What `ensureToken` does |
| --- | --- |
| Community and the demo serial | Checks the serial online on every operation, as `setSerial` does |
| Developer, Enterprise and Perpetual | Gets a token, caches it on disk and refreshes it before it expires, so operations are checked locally |

The token cache is `%LOCALAPPDATA%\EdiFabric\tokens` on Windows, `~/Library/Caches/EdiFabric/tokens` on macOS, and
`$XDG_CACHE_HOME/edifabric/tokens` (or `~/.cache/edifabric/tokens`) on Linux, so every process on the machine reuses
the token. Set `EDIFABRIC_TOKEN_CACHE` to another folder, or to `none` to turn the cache off. When the license server
can't be reached, a cached token that's still valid keeps working; without one, calls return [error 640](#error-codes).

```java
// Every plan (recommended): license the process; tokens are refreshed when they expire within N seconds
EdiFabricX12.ensureToken(serial, 3600);
System.out.println(EdiFabricX12.getTokenExpiration());   // Instant, or null when unset

// Enterprise and Perpetual, when your hosts manage tokens themselves: fetch / validate / set an offline token
String token = EdiFabricX12.getToken(serial);
EdiFabricX12.validateToken(token);
EdiFabricX12.setToken(token);
```

`setSerial` still works, but it checks the serial online on every operation, on every plan. `setToken` is for Enterprise and
Perpetual hosts that fetch and distribute offline tokens themselves.

Self-service offline tokens last 30 days, so refresh them before they expire. If your hosts can't refresh a token, Enterprise and Perpetual can request a 1-year token, and Perpetual gets a new one free every year, if approved. Long-lived tokens are issued after the trial or evaluation period to registered companies using professional email addresses, and are non-refundable once issued. See [how to request one](https://www.edifabric.com/docs/faq/pricing-and-licensing-faqs.html#long-lived-tokens). Treat every token as a secret, and keep it out of source control.

## Model map

`setMap` tells the engine where to find transaction-set models. Keys are
`message:version`. Set `default` to your serial to resolve unmapped transaction
sets through the online spec service, or leave it `null` (or `""`) and map
everything locally.

The example builds that JSON at runtime instead of hard-coding paths. Online
fallback is a `JSONObject` with `default` set to your serial:

```java
JSONObject map = new JSONObject();
map.put("default", serial);
map.put("maps", new JSONObject());

EdiFabricX12.setMap(map.toString());
```

For local models, load a map file and rewrite each entry's `location` to the
folder that actually holds the JSON files (see `demoSetLocalMap` in
`ExampleAllFunctions.java`):

```java
Path mapLocation = Path.of("map").toAbsolutePath().normalize();
JSONObject localMap = new JSONObject(Files.readString(mapLocation.resolve("map.json")));
JSONObject maps = localMap.getJSONObject("maps");
for (String key : maps.keySet()) {
    maps.getJSONObject(key).put("location", mapLocation.toString());
}

EdiFabricX12.setMap(localMap.toString());
```

`map.json` lists each transaction set; `location` is filled in at runtime so the
same file works from any working directory:

```json
{
  "default": "",
  "maps": {
    "837:005010X222A1": { "type": 1, "name": "model837P.json", "location": "" },
    "834:005010X220A1": { "type": 1, "name": "model834.json",  "location": "" }
  }
}
```

You can also mix both: keep `default` as your serial and add local entries under
`maps` for the transaction sets you ship on disk.

All X12 transactions, such as 837P, 834 and 850, are represented as ediFabric Native JSON models. The models are the same on every plan, Community or paid.

**Standard models** come from the [EDI spec library](https://www.edifabric.com/specs/index.html). Open the transaction, for example [837P](https://www.edifabric.com/specs/x12/hipaa/005010/837p.html), and under **Download** select **Native model**. Downloads need a free sign-in, as the Community plan is enough, and accepting the license agreement once; every plan includes 50 spec downloads a day. The specs the public examples use, such as 837P, 834, 835, 850 and 810, are a free sample that downloads without signing in. To parse, you don't need to download standard models at all: with `default` set to your serial, the engine gets them from the online spec service.

**Custom models** come from the [EDI Spec Builder](https://www.edifabric.com/spec-builder/index.html), which you use signed in to your free account. When a trading partner changes the standard, open the transaction in the EDI spec library and select **Customize in Spec Builder**, or import your own OpenEDI file. Edit the OpenEDI schema until it matches the partner's guide and select **Update**. Then, on the **ediFabric Native** tab, select **Download Native**.

![The Download Native button on the ediFabric Native tab of a custom spec in the EDI Spec Builder](model-builder.png)

Save the downloaded file where the map can name it, and add it to `maps` under its `message:version` key, for example `837:005010X222A1`. The file is the compiled layout the engine loads, not the OpenEDI schema. To change a model, edit the spec in the EDI Spec Builder and download it again. See [EDI models](https://www.edifabric.com/docs/edifabric-native/edi-models.html) and [OpenEDI format](https://www.edifabric.com/docs/getting-started/openedi-format.html).

## Configuration JSON

All JSON uses **`snake_case`** keys and is case-insensitive.

### ParseConfig (`parse`)

```json
{
  "validate": { "regex": null, "date_format": null, "time_format": null,
                "skip_seq_count": false, "skip_hl_seq": false,
                "snip_level": 0, "max_errors": 0 },
  "ack":      { "supress_ta1": false, "ak901p": false,
                "gen_for_valid": false, "gen997": false }
}
```

- `validate` — applied when `mode ≥ 2`; `snip_level` is `1`–`4`.
- `ack` — applied when `mode == 3`.

All sections are optional for `parse`.

### SplitConfig (`start_split`)

```json
{
  "split":    { "segment_id": "ST", "segment_depth": 0, "loop_id": null }
}
```

- `split` — required for `start_split`.

Splitting is possible for the following boundaries:

- Transaction - for files that contain batches of transactions.
- Repeating loop - for files that contain batches of loops, such as order lines, claims or benefit enrollments.

The splitter must be configured as follows:

- `segment_id`  — the name of the segment to split by. It must be either ST or the first segment in the repeatable loop (Mandatory).
- `segment_depth` — the depth of the segment in the model hierarchy (Mandatory).
- `loop_id` — the name of the loop for the segment specified in segment_id (Optional).

The values for the splitter are in [EdiNation](https://edination.edifabric.com/), the free X12 editor. Load a file, select **Parse**, and select the first segment of the loop in the **Structure** tab. For example, to split an 837P by loop 2000A, load the 837P sample from **Samples** and select the **HL** segment in loop 2000A. Under **Selected item**, `segment_id` is **Code**, `loop_id` is the last item in **Path**, and `segment_depth` is **Depth**.

> [!NOTE]
> If a segment shows no **Splitter**, the file can't be split by that segment.

The easiest way to get the splitter configuration is to select the copy button next to **Splitter**, which copies the three values as JSON. Paste them as the value of `split`.

![The Splitter of the HL segment in loop 2000A of an 837P, under Selected item in EdiNation](splitter.png)

## Threading

- `parse`, `parseStream`, `build`, `buildWithModels` and sessions can run at once on different threads, for
  different files. The models (`setMap`, `addModel`) are shared.
- Use each session from one thread at a time.
- `startSplit`/`split`, `startMerge`/`merge` and `getResult` are one split and one merge for the process:
  don't interleave them. Use sessions instead.
- Changing the models while files are parsed is safe: a parse uses the models as they were when it looked
  them up.
- `clearCache` forgets the license and the models and closes the sessions: call it when nothing else is running.

## Error codes

`0` is success and `1` means the output buffer was too small. Library-level codes
are exposed as `ErrorCode`, and `getError(code)` returns the message.
Validation codes (elements, segments, transaction sets, groups, and interchanges)
appear in the parse report when `mode ≥ 2`.

**Error 639** means the Community (evaluation) daily quota was exceeded.
Upgrade your plan at [edifabric.com/pricing](https://www.edifabric.com/pricing.html)
if you wish to continue.

### Parser and library

| Code | Meaning |
| --- | --- |
| 1 | The suggested output buffer size is too small |
| 501 | Unexpected error. Contact support@edifabric.com and include a sample project/file to reproduce the issue |
| 502 | No connection to EdiNation API |
| 503 | The model map configuration is invalid. Check the paths and the model file names are correct |
| 611 | The input buffer is either null or its size is nill |
| 612 | The logger failed to log |
| 613 | The map configuration file is invalid |
| 614 | The output capacity must be positive |
| 615 | Models map must be set, or models added, before parsing or splitting |
| 616 | Mode must be any of: 1 - Parse, 2 - Parse and Validate, 3 - Parse and Validate and Acknowledge |
| 617 | Parser failed. Contact support@edifabric.com and include a sample project/file to reproduce the issue |
| 618 | Validation failed. Contact support@edifabric.com and include a sample project/file to reproduce the issue |
| 619 | Validation serializer failed. Contact support@edifabric.com and include a sample project/file to reproduce the issue |
| 620 | The token is invalid. Contact support@edifabric.com for assistance |
| 621 | The configuration file is invalid |
| 622 | The split segment ID must not be blank |
| 623 | Call `startSplit` before splitting |
| 624 | The result can't be retrieved. Contact support@edifabric.com and include a sample project/file to reproduce the issue |
| 625 | Result buffer size mismatched |
| 626 | Call `startMerge` before merging |
| 627 | The output buffer is either null or its size is nill |
| 628 | The serial number is missing or incorrect. `getToken` doesn't work with Developer license |
| 629 | License was not installed. Contact support@edifabric.com for assistance |
| 630 | No license to use this version. Contact support@edifabric.com for assistance |
| 631 | The token has expired. Get and set a new token to continue |
| 632 | The token is missing. Set token to continue |
| 633 | Reached the maximum number of licenses. Set token to continue |
| 634 | Environment not recognized for licensing or reached the maximum number of licenses |
| 635 | Serial or token not found. Either set token or serial to continue |
| 636 | The rate to get serials was exceeded for your license. Wait for 60 seconds and try again or upgrade your license |
| 637 | Invalid JSON. Enable logging for additional details |
| 638 | The operation is not supported by your license |
| 639 | Community daily quota exceeded. Your license has reached its daily call limit. Upgrade your plan at edifabric.com to continue |
| 640 | The license server can't be reached and no valid token is cached. Check the internet connection, firewall and proxy settings, and try again. Contact support@edifabric.com if this continues |
| 641 | The model isn't Native JSON, or has no transaction to map it by and no key was given. Enable logging for additional details |
| 642 | No model was added with this key |
| 643 | No session is open with this handle: it was closed, or cleared with `clear_cache` |
| 644 | The output callback returned other than 0, so the parse was stopped |

## Troubleshooting

**`UnsatisfiedLinkError: Could not load edifabric-x12-tools.dll`** — the library is
not on any searched path. Pass `EdiFabricX12.loadLibrary("/path/to/library")` or set
`EDIFABRIC_X12_LIB`.

**Error 615 on parse** — call `setMap` before parsing or splitting. `clearCache`
resets the map, so reload it afterwards.

**Error 628 / 635 on parse** — license the process first with `ensureToken`, on any plan, or with `setToken` and an offline token.

**Error 633 on ensure_token / get_token** — the plan's machine quota is used up.
Contact support.

**Error 639** — the Community (evaluation) daily quota was exceeded. Wait until
the next day, or [upgrade your plan](https://www.edifabric.com/pricing.html) if
you wish to continue.

**Error 640** — the license server can't be reached and no valid token is cached. Check the
internet connection, firewall and proxy settings. A cached token that's still valid keeps
working, so this happens only before the first token, or after a token expired.

## Links

- [Documentation](https://www.edifabric.com/docs/edifabric-native/introduction.html)
- [Product page](https://www.edifabric.com/edifabric-native.html)
- [Community plan (free signup)](https://www.edifabric.com/pricing.html)
- [Your Account](https://www.edifabric.com/docs/getting-started/your-account.html)
- Support: support@edifabric.com

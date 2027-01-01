package dev.clarity.media;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

public final class MediaBridge {
    private static final MediaBridge.Snapshot EMPTY =
            new MediaBridge.Snapshot(false, false, "", "", "", "", 0.0, 0.0, 0L, null, 0, null);
    private static volatile MediaBridge.Snapshot current = EMPTY;
    private static volatile boolean wanted;
    private static Thread worker;
    private static Process proc;
    private static Path cmdFile;
    private static int artCounter;
    private static int reportCounter;
    private static long nextRestartAtMs;
    public static volatile boolean preferSpotify;
    public static final int EV_START = 0;
    public static final int EV_PAUSE = 1;
    public static final int EV_RESUME = 2;
    private static final ConcurrentLinkedQueue<MediaBridge.Event> EVENTS = new ConcurrentLinkedQueue<>();
    private static String evTitle = "";
    private static boolean evPlaying;
    private static boolean evSeen;
    private static final String WIN_SCRIPT =
            String.join(
                    "\n",
                    "param([string]$CmdFile)",
                    "$ErrorActionPreference = 'SilentlyContinue'",
                    "[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)",
                    "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
                    "$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
                    "function Await($op, $type) {",
                    "  $t = $asTaskGeneric.MakeGenericMethod($type).Invoke($null, @($op))",
                    "  $t.Wait(-1) | Out-Null",
                    "  $t.Result",
                    "}",
                    "$mgrType   = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime]",
                    "$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType=WindowsRuntime]",
                    "$streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType=WindowsRuntime]",
                    "$mgr = Await ($mgrType::RequestAsync()) $mgrType",
                    "if ($mgr -eq $null) { [Console]::Out.WriteLine('{\"error\":\"no media session manager\"}'); exit 1 }",
                    "function Get-Thumb($props) {",
                    "  try {",
                    "    $ref = $props.Thumbnail",
                    "    if ($ref -eq $null) { return $null }",
                    "    $stream = Await ($ref.OpenReadAsync()) $streamType",
                    "    if ($stream -eq $null) { return $null }",
                    "    $net = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream)",
                    "    $ms = New-Object System.IO.MemoryStream",
                    "    $net.CopyTo($ms)",
                    "    $net.Dispose()",
                    "    if ($ms.Length -lt 64) { return $null }",
                    "    return [Convert]::ToBase64String($ms.ToArray())",
                    "  } catch { return $null }",
                    "}",
                    "$lastSig = ''; $lastKey = ''; $id = 0; $thumbSent = $false; $thumbTries = 0; $thumb = $null; $tick = 0",
                    "while ($true) {",
                    "  try {",
                    "    if (Test-Path $CmdFile) {",
                    "      $c = ([System.IO.File]::ReadAllText($CmdFile)).Trim()",
                    "      Remove-Item $CmdFile -Force",
                    "      $cs = $mgr.GetCurrentSession()",
                    "      if ($cs -ne $null) {",
                    "        if ($c -eq 'next')   { $null = $cs.TrySkipNextAsync() }",
                    "        if ($c -eq 'prev')   { $null = $cs.TrySkipPreviousAsync() }",
                    "        if ($c -eq 'toggle') { $null = $cs.TryTogglePlayPauseAsync() }",
                    "      }",
                    "    }",
                    "    if ($true) {",
                    "      $s = $mgr.GetCurrentSession()",
                    "      if ($s -eq $null) {",
                    "        if ($tick % 5 -eq 0) { [Console]::Out.WriteLine('{\"active\":false}') }",
                    "      } else {",
                    "        $props = Await ($s.TryGetMediaPropertiesAsync()) $propsType",
                    "        $tl = $s.GetTimelineProperties()",
                    "        $status = $s.GetPlaybackInfo().PlaybackStatus.ToString()",
                    "        $playing = ($status -eq 'Playing')",
                    "        $start = $tl.StartTime.TotalSeconds; $end = $tl.EndTime.TotalSeconds",
                    "        $dur = $end - $start; if ($dur -lt 0) { $dur = 0 }",
                    "        $pos = $tl.Position.TotalSeconds - $start",
                    "        if ($playing -and $tl.LastUpdatedTime.Year -gt 2000) { $pos += ([DateTimeOffset]::UtcNow - $tl.LastUpdatedTime).TotalSeconds }",
                    "        if ($pos -lt 0) { $pos = 0 }; if ($dur -gt 0 -and $pos -gt $dur) { $pos = $dur }",
                    "        $key = '' + $props.Title + '|' + $props.Artist + '|' + $props.AlbumTitle",
                    "        if ($key -ne $lastKey) { $lastKey = $key; $id++; $thumb = $null; $thumbSent = $false; $thumbTries = 0 }",
                    "        if (-not $thumbSent -and $thumb -eq $null -and $thumbTries -lt 8) { $thumb = Get-Thumb $props; $thumbTries++ }",
                    "        $o = [ordered]@{ active = $true; id = $id; playing = $playing; title = [string]$props.Title; artist = [string]$props.Artist; album = [string]$props.AlbumTitle; app = [string]$s.SourceAppUserModelId; pos = [math]::Round($pos, 2); dur = [math]::Round($dur, 2) }",
                    "        if (-not $thumbSent -and $thumb -ne $null) { $o['thumb'] = $thumb; $thumbSent = $true }",
                    "        $sig = $key + '|' + $status",
                    "        if ($sig -ne $lastSig -or $tick % 5 -eq 0 -or $o.Contains('thumb')) { $lastSig = $sig; [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress)) }",
                    "      }",
                    "      [Console]::Out.Flush()",
                    "    }",
                    "  } catch { }",
                    "  $tick++",
                    "  Start-Sleep -Milliseconds 100",
                    "}");
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).build();
    private static Process followProc;
    private static volatile boolean followOk =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");

    private MediaBridge() {}

    public static MediaBridge.Snapshot local() {
        return current;
    }

    public static List<MediaBridge.Event> drainEvents() {
        ArrayList<MediaBridge.Event> arrayList = new ArrayList<>();

        MediaBridge.Event event;
        while ((event = (MediaBridge.Event) EVENTS.poll()) != null) {
            arrayList.add(event);
        }

        return arrayList;
    }

    static synchronized void observe(String string, boolean bl, long l) {
        string = string == null ? "" : string;
        if (!evSeen) {
            evSeen = true;
            evTitle = string;
            evPlaying = bl;
        } else if (!string.equals(evTitle)) {
            if (bl && !string.isEmpty()) {
                EVENTS.add(new MediaBridge.Event(0, string, l));
            }

            evTitle = string;
            evPlaying = bl;
            if (EVENTS.size() > 32) {
                EVENTS.poll();
            }
        } else {
            if (bl != evPlaying) {
                EVENTS.add(new MediaBridge.Event(bl ? 2 : 1, string, l));
                evPlaying = bl;
                if (EVENTS.size() > 32) {
                    EVENTS.poll();
                }
            }
        }
    }

    public static MediaBridge.Snapshot get() {
        if (preferSpotify) {
            MediaBridge.Snapshot snapshot = SpotifyApi.fresh();
            if (snapshot != null) {
                MediaBridge.Snapshot snapshot1 = current;
                if (snapshot1.active
                        && snapshot1.playing
                        && "Spotify".equals(snapshot1.app)
                        && snapshot1.reportNanos > snapshot.reportNanos
                        && !snapshot1.title.trim().equalsIgnoreCase(snapshot.title.trim())) {
                    return snapshot1;
                }

                return snapshot;
            }
        }

        return current;
    }

    public static synchronized void ensureStarted() {
        wanted = true;
        if (worker == null || !worker.isAlive()) {
            if (System.currentTimeMillis() >= nextRestartAtMs) {
                nextRestartAtMs = System.currentTimeMillis() + 5000L;
                String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
                Runnable runnable;
                if (string.contains("win")) {
                    runnable = MediaBridge::runWindows;
                } else if (string.contains("mac")) {
                    runnable = MediaBridge::runMac;
                } else {
                    runnable = MediaBridge::runLinux;
                }

                worker = new Thread(runnable, "Clarity-MediaBridge");
                worker.setDaemon(true);
                worker.start();
            }
        }
    }

    public static synchronized void stop() {
        wanted = false;
        Process process = proc;
        if (process != null) {
            process.destroyForcibly();
        }

        proc = null;
        Process process1 = followProc;
        if (process1 != null) {
            process1.destroyForcibly();
        }

        followProc = null;
        Thread thread = worker;
        if (thread != null) {
            thread.interrupt();
        }

        worker = null;
        current = EMPTY;
    }

    public static void next() {
        command("next");
    }

    public static void previous() {
        command("prev");
    }

    public static void playPause() {
        command("toggle");
    }

    private static void command(String string) {
        String string1 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        Thread thread =
                new Thread(
                        () -> {
                            try {
                                if (string1.contains("win")) {
                                    Path path = cmdFile;
                                    if (path != null) {
                                        Files.writeString(path, string, StandardCharsets.UTF_8);
                                    }
                                } else if (string1.contains("mac")) {
                                    String string4 =
                                            switch (string) {
                                                case "next" ->
                                                        "next";
                                                case "prev" ->
                                                        "previous";
                                                default -> "togglePlayPause";
                                            };
                                    new ProcessBuilder("nowplaying-cli", string4)
                                            .redirectErrorStream(true)
                                            .start()
                                            .waitFor(3L, TimeUnit.SECONDS);
                                } else {
                                    String string5 =
                                            switch (string) {
                                                case "next" ->
                                                        "next";
                                                case "prev" ->
                                                        "previous";
                                                default -> "play-pause";
                                            };
                                    new ProcessBuilder("playerctl", string5)
                                            .redirectErrorStream(true)
                                            .start()
                                            .waitFor(3L, TimeUnit.SECONDS);
                                }
                            } catch (Throwable throwable) {
                            }
                        },
                        "Clarity-MediaCmd");
        thread.setDaemon(true);
        thread.start();
    }

    private static void apply(
            boolean bl,
            boolean bl1,
            String string,
            String string1,
            String string2,
            String string3,
            double d,
            double e,
            byte[] b,
            boolean bl2) {
        MediaBridge.Snapshot snapshot = current;
        if (!bl) {
            int j = snapshot.art != null ? ++artCounter + 1000 : snapshot.artVersion;
            current =
                    new MediaBridge.Snapshot(
                            false, false, "", "", "", "", 0.0, 0.0, 0L, null, j, null);
        } else {
            boolean bl3 =
                    snapshot.active
                            && !bl2
                            && eq(snapshot.title, string)
                            && eq(snapshot.artist, string1);
            byte[] c = bl3 ? snapshot.art : null;
            int i = snapshot.artVersion;
            if (b != null) {
                c = b;
                i = ++artCounter + 1000;
            } else if (!bl3 && snapshot.art != null) {
                i = ++artCounter + 1000;
            }

            double f = d;
            long l = System.nanoTime();
            if (bl3 && snapshot.playing == bl1 && Math.abs(snapshot.durSec - e) < 0.5) {
                double g = snapshot.position();
                if (Math.abs(g - d) < 1.25) {
                    f = snapshot.posSec;
                    l = snapshot.stampNanos;
                }
            }

            MediaBridge.Snapshot snapshot1 =
                    new MediaBridge.Snapshot(
                            true, bl1, string, string1, string2, string3, f, e, l, c, i, null);
            snapshot1.reportPos = d;
            snapshot1.reportNanos = System.nanoTime();
            snapshot1.reportSeq = ++reportCounter;
            current = snapshot1;
        }
    }

    private static boolean eq(String string, String string1) {
        return string == null ? string1 == null : string.equals(string1);
    }

    private static void fail(String string) {
        current =
                new MediaBridge.Snapshot(
                        false,
                        false,
                        "",
                        "",
                        "",
                        "",
                        0.0,
                        0.0,
                        0L,
                        null,
                        current.artVersion,
                        string);
    }

    private static void runWindows() {
        try {
            Path path = Path.of(System.getProperty("java.io.tmpdir"), "clarity_media");
            Files.createDirectories(path);
            Path path1 = path.resolve("media.ps1");
            byte[] b = WIN_SCRIPT.getBytes(StandardCharsets.UTF_8);
            byte[] c = new byte[] {-17, -69, -65};
            byte[] d = new byte[c.length + b.length];
            System.arraycopy(c, 0, d, 0, c.length);
            System.arraycopy(b, 0, d, c.length, b.length);
            Files.write(path1, d);
            cmdFile = path.resolve("cmd.txt");
            Files.deleteIfExists(cmdFile);
            ProcessBuilder processBuilder =
                    new ProcessBuilder(
                            "powershell.exe",
                            "-NoProfile",
                            "-NonInteractive",
                            "-WindowStyle",
                            "Hidden",
                            "-ExecutionPolicy",
                            "Bypass",
                            "-File",
                            path1.toString(),
                            cmdFile.toString());
            processBuilder.redirectErrorStream(false);
            processBuilder.redirectError(Redirect.DISCARD);
            Process process = processBuilder.start();
            proc = process;

            try (BufferedReader bufferedReader =
                    new BufferedReader(
                            new InputStreamReader(
                                    process.getInputStream(), StandardCharsets.UTF_8))) {
                int i = -1;

                String string;
                while (wanted && (string = bufferedReader.readLine()) != null) {
                    if (!string.isEmpty() && string.charAt(0) == '\ufeff') {
                        string = string.substring(1);
                    }

                    if (!string.isEmpty() && string.charAt(0) == '{') {
                        try {
                            JsonObject jsonObject =
                                    JsonParser.parseString(string).getAsJsonObject();
                            if (jsonObject.has("error")) {
                                fail(jsonObject.get("error").getAsString());
                                break;
                            }

                            if (jsonObject.has("active")
                                    && jsonObject.get("active").getAsBoolean()) {
                                int j = jsonObject.get("id").getAsInt();
                                byte[] e = null;
                                if (jsonObject.has("thumb")) {
                                    e =
                                            Base64.getDecoder()
                                                    .decode(jsonObject.get("thumb").getAsString());
                                }

                                observe(
                                        str(jsonObject, "title"),
                                        jsonObject.get("playing").getAsBoolean(),
                                        System.nanoTime() - 50000000L);
                                apply(
                                        true,
                                        jsonObject.get("playing").getAsBoolean(),
                                        str(jsonObject, "title"),
                                        str(jsonObject, "artist"),
                                        str(jsonObject, "album"),
                                        friendlyApp(str(jsonObject, "app")),
                                        jsonObject.get("pos").getAsDouble(),
                                        jsonObject.get("dur").getAsDouble(),
                                        e,
                                        j != i);
                                i = j;
                            } else {
                                apply(false, false, "", "", "", "", 0.0, 0.0, null, false);
                            }
                        } catch (Throwable throwable) {
                        }
                    }
                }
            }

            process.destroyForcibly();
        } catch (Throwable throwable2) {
            fail("PowerShell unavailable");
        }
    }

    private static String str(JsonObject jsonObject, String string) {
        return jsonObject.has(string) && !jsonObject.get(string).isJsonNull()
                ? jsonObject.get(string).getAsString()
                : "";
    }

    private static String friendlyApp(String string) {
        String string1 = string == null ? "" : string.toLowerCase(Locale.ROOT);
        if (string1.contains("spotify")) {
            return "Spotify";
        } else if (string1.contains("chrome")) {
            return "Chrome";
        } else if (string1.contains("msedge") || string1.contains("edge")) {
            return "Edge";
        } else if (string1.contains("firefox")) {
            return "Firefox";
        } else if (string1.contains("brave")) {
            return "Brave";
        } else if (string1.contains("opera")) {
            return "Opera";
        } else if (string1.contains("vlc")) {
            return "VLC";
        } else {
            return !string1.contains("music") && !string1.contains("itunes") ? "" : "Music";
        }
    }

    public static boolean liveEventsAvailable() {
        return followOk;
    }

    private static void runLinuxFollow() {
        while (wanted && !Thread.currentThread().isInterrupted()) {
            try {
                String string = "\u001f";
                String[] strings1 = new String[] {"playerctl", "--follow", "metadata", "--format", null};
                String string2 = String.valueOf(string);
                strings1[4] = "{{status}}" + string2 + "{{title}}";
                Process process =
                        new ProcessBuilder(strings1)
                                .redirectErrorStream(false)
                                .redirectError(Redirect.DISCARD)
                                .start();
                followProc = process;
                followOk = true;

                String string1;
                try (BufferedReader bufferedReader =
                        new BufferedReader(
                                new InputStreamReader(
                                        process.getInputStream(), StandardCharsets.UTF_8))) {
                    while (wanted && (string1 = bufferedReader.readLine()) != null) {
                        long l = System.nanoTime();
                        String[] strings = string1.split(string, -1);
                        if (strings.length >= 2) {
                            observe(strings[1], "Playing".equalsIgnoreCase(strings[0].trim()), l);
                        }
                    }
                }

                process.destroyForcibly();
            } catch (Throwable throwable1) {
            }

            try {
                Thread.sleep(2000L);
            } catch (InterruptedException interruptedException) {
                return;
            }
        }
    }

    private static void runLinux() {
        Thread thread = new Thread(MediaBridge::runLinuxFollow, "Clarity-MediaFollow");
        thread.setDaemon(true);
        thread.start();
        String string = null;
        String string1 = "";
        int i = 0;
        boolean bl = false;

        while (wanted && !Thread.currentThread().isInterrupted()) {
            try {
                String string2 = "\u001f";
                String[] strings1 = new String[] {"playerctl", "metadata", "--format", null};
                String string12 = String.valueOf(string2);
                String string11 = String.valueOf(string2);
                String string10 = String.valueOf(string2);
                String string9 = String.valueOf(string2);
                String string8 = String.valueOf(string2);
                String string7 = String.valueOf(string2);
                String string6 = String.valueOf(string2);
                strings1[3] =
                        "{{status}}"
                                + string6
                                + "{{title}}"
                                + string7
                                + "{{artist}}"
                                + string8
                                + "{{album}}"
                                + string9
                                + "{{mpris:length}}"
                                + string10
                                + "{{position}}"
                                + string11
                                + "{{mpris:artUrl}}"
                                + string12
                                + "{{playerName}}";
                Process process =
                        new ProcessBuilder(strings1)
                                .redirectErrorStream(false)
                                .redirectError(Redirect.DISCARD)
                                .start();
                BufferedReader bufferedReader =
                        new BufferedReader(
                                new InputStreamReader(
                                        process.getInputStream(), StandardCharsets.UTF_8));

                String string3;
                try {
                    string3 = bufferedReader.readLine();
                } catch (Throwable throwable1) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable throwable) {
                        throwable1.addSuppressed(throwable);
                    }

                    throw throwable1;
                }

                bufferedReader.close();
                process.waitFor(3L, TimeUnit.SECONDS);
                if (string3 != null && process.exitValue() == 0) {
                    String[] strings = string3.split(string2, -1);
                    if (strings.length >= 8) {
                        boolean bl1 = "Playing".equalsIgnoreCase(strings[0]);
                        double d = parseMicros(strings[4]);
                        double e = parseMicros(strings[5]);
                        String string16 = strings[1];
                        String string17 = strings[2];
                        String string15 = String.valueOf(strings[3]);
                        String string14 = String.valueOf(string17);
                        String string13 = String.valueOf(string16);
                        String string4 = string13 + "|" + string14 + "|" + string15;
                        boolean bl2 = !string4.equals(string1);
                        if (bl2) {
                            string1 = string4;
                            i++;
                            string = null;
                        }

                        byte[] b = null;
                        String string5 = strings[6];
                        if (string5 != null && !string5.isBlank() && !string5.equals(string)) {
                            b = fetchArt(string5);
                            if (b != null) {
                                string = string5;
                            }
                        }

                        apply(
                                true,
                                bl1,
                                strings[1],
                                strings[2],
                                strings[3],
                                cap(strings[7]),
                                e,
                                d,
                                b,
                                bl2);
                    }
                } else {
                    apply(false, false, "", "", "", "", 0.0, 0.0, null, false);
                }
            } catch (IOException iOException) {
                if (!bl) {
                    fail("playerctl not found");
                    bl = true;
                }
            } catch (InterruptedException interruptedException1) {
                return;
            } catch (Throwable throwable2) {
            }

            try {
                Thread.sleep(500L);
            } catch (InterruptedException interruptedException) {
                return;
            }
        }
    }

    private static double parseMicros(String string) {
        try {
            return Double.parseDouble(string.trim()) / 1000000.0;
        } catch (Throwable throwable) {
            return 0.0;
        }
    }

    private static String cap(String string) {
        if (string != null && !string.isEmpty()) {
            String string1 = string.toLowerCase(Locale.ROOT);
            if (string1.startsWith("spotify")) {
                return "Spotify";
            }

            if (string1.startsWith("chrom")) {
                return "Chrome";
            }

            if (string1.startsWith("firefox")) {
                return "Firefox";
            }

            char c = Character.toUpperCase(string1.charAt(0));
            String string3 = String.valueOf(string1.substring(1));
            String string2 = String.valueOf(c);
            return string2 + string3;
        } else {
            return "";
        }
    }

    private static byte[] fetchArt(String string) {
        try {
            if (string.startsWith("file://")) {
                return Files.readAllBytes(Path.of(URI.create(string)));
            }

            if (string.startsWith("http://") || string.startsWith("https://")) {
                var httpResponse =
                        HTTP.send(
                                HttpRequest.newBuilder(URI.create(string))
                                        .timeout(Duration.ofSeconds(6L))
                                        .GET()
                                        .build(),
                                BodyHandlers.ofByteArray());
                if (httpResponse.statusCode() == 200
                        && ((byte[]) httpResponse.body()).length > 64) {
                    return (byte[]) httpResponse.body();
                }
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static void runMac() {
        String string = "";
        int i = 0;
        String string1 = "";
        boolean bl = false;

        while (wanted && !Thread.currentThread().isInterrupted()) {
            try {
                Process process =
                        new ProcessBuilder(
                                        "nowplaying-cli",
                                        "get",
                                        "title",
                                        "artist",
                                        "album",
                                        "duration",
                                        "elapsedTime",
                                        "playbackRate",
                                        "artworkData")
                                .redirectErrorStream(false)
                                .redirectError(Redirect.DISCARD)
                                .start();
                ArrayList<String> arrayList = new ArrayList<>();
                BufferedReader bufferedReader =
                        new BufferedReader(
                                new InputStreamReader(
                                        process.getInputStream(), StandardCharsets.UTF_8));

                String string2;
                try {
                    while ((string2 = bufferedReader.readLine()) != null) {
                        arrayList.add(string2);
                    }
                } catch (Throwable throwable2) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable throwable) {
                        throwable2.addSuppressed(throwable);
                    }

                    throw throwable2;
                }

                bufferedReader.close();
                process.waitFor(3L, TimeUnit.SECONDS);
                if (arrayList.size() >= 6 && !"(null)".equals(arrayList.get(0))) {
                    String string9 = nn((String) arrayList.get(0));
                    string2 = nn((String) arrayList.get(1));
                    String string3 = nn((String) arrayList.get(2));
                    double d = num((String) arrayList.get(3));
                    double e = num((String) arrayList.get(4));
                    double f = num((String) arrayList.get(5));
                    String string8 = String.valueOf(string3);
                    String string7 = String.valueOf(string2);
                    String string6 = String.valueOf(string9);
                    String string4 = string6 + "|" + string7 + "|" + string8;
                    boolean bl1 = !string4.equals(string);
                    if (bl1) {
                        string = string4;
                        i++;
                        string1 = "";
                    }

                    byte[] b = null;
                    if (arrayList.size() >= 7
                            && !"(null)".equals(arrayList.get(6))
                            && !((String) arrayList.get(6)).isBlank()) {
                        String string5 = Integer.toString(((String) arrayList.get(6)).hashCode());
                        if (!string5.equals(string1)) {
                            try {
                                b = Base64.getDecoder().decode(((String) arrayList.get(6)).trim());
                                string1 = string5;
                            } catch (Throwable throwable1) {
                            }
                        }
                    }

                    apply(true, f > 0.0, string9, string2, string3, "", e, d, b, bl1);
                } else {
                    apply(false, false, "", "", "", "", 0.0, 0.0, null, false);
                }
            } catch (IOException iOException) {
                if (!bl) {
                    fail("nowplaying-cli not found");
                    bl = true;
                }
            } catch (InterruptedException interruptedException1) {
                return;
            } catch (Throwable throwable3) {
            }

            try {
                Thread.sleep(1000L);
            } catch (InterruptedException interruptedException) {
                return;
            }
        }
    }

    private static String nn(String string) {
        return string != null && !"(null)".equals(string) ? string : "";
    }

    private static double num(String string) {
        try {
            return Double.parseDouble(string.trim());
        } catch (Throwable throwable) {
            return 0.0;
        }
    }

    static {
        Runtime.getRuntime()
                .addShutdownHook(
                        new Thread(
                                () -> {
                                    Process process = proc;
                                    if (process != null) {
                                        process.destroyForcibly();
                                    }
                                },
                                "Clarity-MediaBridge-Shutdown"));
    }

    public record Event(int kind, String title, long nanos) {}

    public static final class Snapshot {
        public final boolean active;
        public final boolean playing;
        public final String title;
        public final String artist;
        public final String album;
        public final String app;
        public final double posSec;
        public final double durSec;
        public final long stampNanos;
        public final byte[] art;
        public final int artVersion;
        public final String error;
        public double reportPos;
        public long reportNanos;
        public int reportSeq;
        public double reportErr = -1.0;
        public String trackId = "";

        Snapshot(
                boolean bl,
                boolean bl1,
                String string,
                String string1,
                String string2,
                String string3,
                double d,
                double e,
                long l,
                byte[] b,
                int i,
                String string4) {
            this.active = bl;
            this.playing = bl1;
            this.title = string;
            this.artist = string1;
            this.album = string2;
            this.app = string3;
            this.posSec = d;
            this.durSec = e;
            this.stampNanos = l;
            this.art = b;
            this.artVersion = i;
            this.error = string4;
            this.reportPos = d;
            this.reportNanos = l;
        }

        public double position() {
            double d = this.posSec;
            if (this.playing) {
                d += (System.nanoTime() - this.stampNanos) / 1.0E9;
            }

            if (this.durSec > 0.0) {
                d = Math.min(d, this.durSec);
            }

            return Math.max(0.0, d);
        }

        public double remaining() {
            return this.durSec > 0.0 ? Math.max(0.0, this.durSec - this.position()) : -1.0;
        }
    }
}

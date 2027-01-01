package me.donutprofit;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the Spotify app is playing. Windows already knows this (it is what the volume pop-up shows), so a small
 * PowerShell loop asks it once a second. No Spotify login, and passes on skip, back and pause.
 */
final class Music {
    record Line(long at, String text) {}

    static volatile String title = "", artist = "", album = "", problem = "";
    static volatile long duration;
    static volatile boolean playing;
    private static volatile long position, heardAt;
    private static Process helper;
    private static long startedAt;

    // only single quotes in here, so it passes cleanly as one argument
    private static final String SCRIPT = String.join("\n",
            "$ErrorActionPreference = 'Stop'",
            "try {",
            "  Add-Type -AssemblyName System.Runtime.WindowsRuntime",
            "  $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {",
            "    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and",
            "    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
            "  function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $null = $t.Wait(5000); $t.Result }",
            "  $kind = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime]",
            "  $props = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType=WindowsRuntime]",
            "  $manager = Await ($kind::RequestAsync()) $kind",
            "  function B($text) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$text)) }",
            "  $orders = New-Object IO.StreamReader([Console]::OpenStandardInput())",
            "  $order = $orders.ReadLineAsync()",
            "  $s = $null",
            "  $wait = 0",
            "  while (Get-Process -Id PARENT -ErrorAction SilentlyContinue) {",
            "    if ($order.IsCompleted) {",
            "      $word = $order.Result",
            "      if ($word -eq $null) { break }",
            "      try {",
            "        if ($s -and $word -eq 'next') { $null = Await ($s.TrySkipNextAsync()) ([bool]) }",
            "        if ($s -and $word -eq 'prev') { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) }",
            "        if ($s -and $word -eq 'toggle') { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) }",
            "      } catch { }",
            "      $order = $orders.ReadLineAsync()",
            "      $wait = 2",
            "    }",
            "    if ($wait -gt 0) { $wait--; Start-Sleep -Milliseconds 100; continue }",
            "    $wait = 6",
            "    $line = 'N'",
            "    try {",
            "      $s = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1",
            "      if ($s) {",
            "        $m = Await ($s.TryGetMediaPropertiesAsync()) $props",
            "        $t = $s.GetTimelineProperties()",
            "        $on = [string]$s.GetPlaybackInfo().PlaybackStatus -eq 'Playing'",
            "        $pos = $t.Position.TotalMilliseconds",
            "        if ($on) { $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds }",
            "        $line = 'S|' + [int]$on + '|' + [long]$pos + '|' + [long]$t.EndTime.TotalMilliseconds + '|' + (B $m.Title) + '|' + (B $m.Artist) + '|' + (B $m.AlbumTitle)",
            "      }",
            "    } catch { }",
            "    [Console]::Out.WriteLine($line)",
            "    [Console]::Out.Flush()",
            "    Start-Sleep -Milliseconds 100",
            "  }",
            "} catch { [Console]::Out.WriteLine('E|' + $_.Exception.Message) }");

    /** Called every game tick: runs the helper only while Music is switched on. */
    static void tick() {
        if (!Settings.music) {
            stop();
            return;
        }
        if (helper != null && helper.isAlive()) return;
        if (System.currentTimeMillis() - startedAt < 15000) return; // don't hammer a helper that keeps failing
        startedAt = System.currentTimeMillis();
        if (!System.getProperty("os.name", "").startsWith("Windows")) {
            problem = "Music only works on Windows";
            return;
        }
        try {
            Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                    SCRIPT.replace("PARENT", String.valueOf(ProcessHandle.current().pid())))
                    .redirectErrorStream(true).start();
            helper = p;
            Runtime.getRuntime().addShutdownHook(new Thread(p::destroy));
            Thread reader = new Thread(() -> {
                try (var in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    for (String line; (line = in.readLine()) != null; ) read(line, System.currentTimeMillis());
                } catch (Exception ignored) {
                    // the helper was closed
                }
            }, "donutprofit-music");
            reader.setDaemon(true);
            reader.start();
        } catch (Exception e) {
            problem = "Couldn't start the song reader";
        }
    }

    /** "next", "prev" or "toggle", for the Spotify app. */
    static void send(String word) {
        if (helper == null || !helper.isAlive()) return;
        try {
            helper.getOutputStream().write((word + "\n").getBytes(StandardCharsets.US_ASCII));
            helper.getOutputStream().flush();
        } catch (java.io.IOException ignored) {
            // the helper has just closed
        }
    }

    private static void stop() {
        if (helper == null) return;
        helper.destroy();
        helper = null;
        startedAt = 0;
        title = artist = album = problem = "";
        playing = false;
    }

    static void read(String line, long now) {
        String[] part = line.split("\\|", -1);
        if (part[0].equals("N")) {
            title = artist = album = problem = "";
            playing = false;
        } else if (part[0].equals("S") && part.length == 7) {
            try {
                playing = part[1].equals("1");
                position = Long.parseLong(part[2]);
                duration = Long.parseLong(part[3]);
                heardAt = now;
                artist = decode(part[5]);
                album = decode(part[6]);
                title = decode(part[4]);
                problem = "";
            } catch (IllegalArgumentException ignored) {
                // a half-written line
            }
        } else if (!line.isBlank()) {
            problem = line.startsWith("E|") ? line.substring(2) : line;
        }
    }

    private static String decode(String text) {
        return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
    }

    /** Milliseconds into the song, moving smoothly between reports. */
    static long now(long clock) {
        long at = position + (playing ? clock - heardAt : 0);
        return Math.max(0, duration > 0 ? Math.min(at, duration) : at);
    }

    private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d\\d(?:\\.\\d+)?)]");

    /** "[01:02.50] words" lines, in time order. */
    static List<Line> parse(String lrc) {
        List<Line> lines = new ArrayList<>();
        for (String row : lrc.split("\n")) {
            Matcher m = STAMP.matcher(row);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                times.add(Long.parseLong(m.group(1)) * 60000 + Math.round(Double.parseDouble(m.group(2)) * 1000));
                end = m.end();
            }
            String text = row.substring(end).trim();
            for (long at : times) lines.add(new Line(at, text));
        }
        lines.sort((a, b) -> Long.compare(a.at(), b.at()));
        return lines;
    }

    /** The line being sung at this time, or -1 before the first. */
    static int current(List<Line> lines, long at) {
        int i = -1;
        while (i + 1 < lines.size() && lines.get(i + 1).at() <= at) i++;
        return i;
    }
}

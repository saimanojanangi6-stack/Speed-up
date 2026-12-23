package com.speedup.assistant;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a spoken sentence into a command. Plain Java, so it can be tested without a phone. */
public final class CommandParser {
    public enum Type { OPEN_APP, CALL, MESSAGE, SEARCH, YOUTUBE, NAVIGATE, ALARM, TIMER,
        TORCH_ON, TORCH_OFF, VOLUME_UP, VOLUME_DOWN, BATTERY, TIME, DATE, CAMERA,
        WIFI, BLUETOOTH, SETTINGS, HELP, UNKNOWN }

    public static final class Command {
        public final Type type;
        public final String target;   // app, contact, query or label
        public final String body;     // message text
        public final int hour, minute, seconds;
        Command(Type type, String target, String body, int hour, int minute, int seconds) {
            this.type = type; this.target = target; this.body = body;
            this.hour = hour; this.minute = minute; this.seconds = seconds;
        }
    }

    private static final String[] WORDS = {"zero", "one", "two", "three", "four", "five",
        "six", "seven", "eight", "nine", "ten"};

    private static Command of(Type t) { return new Command(t, "", "", 0, 0, 0); }
    private static Command of(Type t, String target) { return new Command(t, target.trim(), "", 0, 0, 0); }

    private static Matcher match(String regex, String s) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(s);
        return m.matches() ? m : null;
    }

    public static Command parse(String input) {
        String s = input == null ? "" : input.trim().replaceAll("\\s+", " ");
        s = s.replaceAll("[.?!]+$", "");
        s = s.replaceAll("(?i)^(hey |ok |okay )?speed ?up[, ]+", "");
        s = s.replaceAll("(?i)^(can you |could you |please )+", "").replaceAll("(?i) please$", "");
        String l = s.toLowerCase(Locale.ROOT);
        Matcher m;

        if (l.equals("help") || l.equals("what can you do")) return of(Type.HELP);

        if (match("(turn on|switch on|start) (the )?(torch|flash ?light)|(torch|flash ?light) on|turn (the )?(torch|flash ?light) on", l) != null) return of(Type.TORCH_ON);
        if (match("(turn off|switch off|stop) (the )?(torch|flash ?light)|(torch|flash ?light) off|turn (the )?(torch|flash ?light) off", l) != null) return of(Type.TORCH_OFF);
        if (match("(volume up|increase (the )?volume|turn up (the )?volume|louder)", l) != null) return of(Type.VOLUME_UP);
        if (match("(volume down|decrease (the )?volume|turn down (the )?volume|quieter)", l) != null) return of(Type.VOLUME_DOWN);
        if (match(".*\\bbattery\\b( level| status| percentage)?", l) != null) return of(Type.BATTERY);
        if (match("(what('s| is) the time|what time is it|tell me the time|time)( now)?", l) != null) return of(Type.TIME);
        if (match("(what('s| is) (the |today's )date( today)?|what day is it( today)?|date)", l) != null) return of(Type.DATE);
        if (match("(open (the )?camera|take a (photo|picture|selfie))", l) != null) return of(Type.CAMERA);
        if (match("(open )?wi-?fi( settings)?", l) != null) return of(Type.WIFI);
        if (match("(open )?bluetooth( settings)?", l) != null) return of(Type.BLUETOOTH);
        if (match("(open )?(phone )?settings", l) != null) return of(Type.SETTINGS);

        if ((m = match("(?:set |start )?(?:a |an )?timer (?:for )?(\\w+) (second|minute|hour)s?", s)) != null)
            return timer(m.group(1), m.group(2), "Speed Up timer");
        if ((m = match("remind me in (\\w+) (second|minute|hour)s? (?:to |about )?(.+)", s)) != null)
            return timer(m.group(1), m.group(2), m.group(3));

        if ((m = match("(?:set (?:an? )?alarm|wake me(?: up)?) (?:for |at )?(\\d{1,2})(?:[:. ]?(\\d{2}))? ?([ap]\\.? ?m\\.?)?", s)) != null) {
            int h = Integer.parseInt(m.group(1));
            int min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
            String half = m.group(3) == null ? "" : m.group(3).toLowerCase(Locale.ROOT);
            if (min > 59 || h > 23 || (!half.isEmpty() && (h < 1 || h > 12))) return of(Type.UNKNOWN);
            if (half.startsWith("p") && h < 12) h += 12;
            if (half.startsWith("a") && h == 12) h = 0;
            return new Command(Type.ALARM, "", "", h, min, 0);
        }

        if ((m = match("(?:send (?:a )?(?:message|sms|text) to|message|text) (.+?) (?:saying|that) (.+)", s)) != null)
            return new Command(Type.MESSAGE, m.group(1).trim(), m.group(2).trim(), 0, 0, 0);
        if ((m = match("(?:send (?:a )?(?:message|sms|text) to|message|text) (\\S+)(?: (.+))?", s)) != null)
            return new Command(Type.MESSAGE, m.group(1), m.group(2) == null ? "" : m.group(2), 0, 0, 0);

        if ((m = match("(?:call|dial|phone) (.+)", s)) != null) return of(Type.CALL, m.group(1));
        if ((m = match("(?:play|search youtube for) (.+?)(?: on youtube)?", s)) != null) return of(Type.YOUTUBE, m.group(1));
        if ((m = match("(?:navigate to|directions to|take me to) (.+)", s)) != null) return of(Type.NAVIGATE, m.group(1));
        if ((m = match("(?:search(?: for)?|google) (.+)", s)) != null) return of(Type.SEARCH, m.group(1));
        if ((m = match("(?:open|launch|start) (.+?)(?: app)?", s)) != null) return of(Type.OPEN_APP, m.group(1));
        return of(Type.UNKNOWN);
    }

    private static Command timer(String amount, String unit, String label) {
        int n = -1;
        String a = amount.toLowerCase(Locale.ROOT);
        if (a.equals("a") || a.equals("an")) n = 1;
        for (int i = 0; i < WORDS.length; i++) if (WORDS[i].equals(a)) n = i;
        if (a.matches("\\d{1,5}")) n = Integer.parseInt(a);
        String u = unit.toLowerCase(Locale.ROOT);
        long secs = (long) n * (u.equals("hour") ? 3600 : u.equals("minute") ? 60 : 1);
        if (secs < 1 || secs > 86400) return of(Type.UNKNOWN);
        return new Command(Type.TIMER, label.trim(), "", 0, 0, (int) secs);
    }
}

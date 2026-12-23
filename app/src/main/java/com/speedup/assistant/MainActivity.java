package com.speedup.assistant;

import android.Manifest;
import android.app.Activity;
import android.app.SearchManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements RecognitionListener {
    private static final int REQ_MIC = 1, REQ_CONTACTS = 2;
    private static final String EXAMPLES = "Try saying:\n• Open WhatsApp\n• Call 98765 43210, or call a contact\n"
        + "• Message Ravi saying I will be late\n• Set alarm for 6:30 am\n• Set a timer for 5 minutes\n"
        + "• Remind me in 10 minutes to drink water\n• Turn on flashlight\n• Play lo-fi music on YouTube\n"
        + "• Search for DevOps roadmap\n• Navigate to Guntur\n• Volume up, battery, time, date\n• Open camera, Wi-Fi, Bluetooth";

    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady, listening;
    private TextView log;
    private ScrollView scroll;
    private Button mic;
    private CommandParser.Command waitingForContacts;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.getDefault());
                ttsReady = true;
            }
        });
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(this);
        } else {
            append("Speech recognition is not available on this phone. Install or enable the Google app. You can still type commands.");
        }
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(dp(20), dp(20), dp(20), dp(20));

        TextView title = new TextView(this);
        title.setText("⚡ Speed Up");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        root.addView(title);

        log = new TextView(this);
        log.setText(EXAMPLES);
        log.setTextSize(16);
        log.setTextColor(Color.parseColor("#CBD5E1"));
        log.setPadding(0, dp(16), 0, dp(16));
        scroll = new ScrollView(this);
        scroll.addView(log);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        mic = new Button(this);
        mic.setText("🎤");
        mic.setTextSize(36);
        mic.setContentDescription("Speak a command");
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#4F46E5"));
        mic.setBackground(circle);
        mic.setOnClickListener(v -> toggleListening());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(96), dp(96));
        p.gravity = Gravity.CENTER_HORIZONTAL;
        p.bottomMargin = dp(16);
        root.addView(mic, p);

        EditText typed = new EditText(this);
        typed.setHint("…or type a command");
        typed.setTextColor(Color.WHITE);
        typed.setHintTextColor(Color.GRAY);
        typed.setSingleLine(true);
        typed.setImeOptions(EditorInfo.IME_ACTION_SEND);
        typed.setOnEditorActionListener((v, id, e) -> {
            String text = typed.getText().toString().trim();
            if (!text.isEmpty()) { typed.setText(""); handle(text); }
            return true;
        });
        root.addView(typed);
        setContentView(root);
    }

    private void toggleListening() {
        if (recognizer == null) { say("Voice input is not available. Please type the command."); return; }
        if (listening) { recognizer.stopListening(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (tts != null) tts.stop();
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag());
        setListening(true);
        recognizer.startListening(i);
    }

    private void setListening(boolean on) {
        listening = on;
        mic.setText(on ? "●" : "🎤");
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        boolean granted = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        if (code == REQ_MIC) {
            if (granted) toggleListening();
            else say("I need the microphone to hear you.");
        } else if (code == REQ_CONTACTS && waitingForContacts != null) {
            CommandParser.Command c = waitingForContacts;
            waitingForContacts = null;
            if (granted) run(c);
            else say("Without contacts access, say the phone number instead.");
        }
    }

    private void append(String line) {
        log.append("\n\n" + line);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void say(String text) {
        append("Speed Up: " + text);
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reply");
    }

    private void handle(String text) {
        append("You: " + text);
        run(CommandParser.parse(text));
    }

    private boolean launch(Intent i, String reply) {
        try {
            startActivity(i);
            say(reply);
            return true;
        } catch (Exception e) {
            say("No app on this phone can do that.");
            return false;
        }
    }

    private void web(String url, String reply) {
        launch(new Intent(Intent.ACTION_VIEW, Uri.parse(url)), reply);
    }

    private void run(CommandParser.Command c) {
        switch (c.type) {
            case OPEN_APP: openApp(c.target); break;
            case CALL:
            case MESSAGE: contactAction(c); break;
            case SEARCH:
                launch(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, c.target), "Searching for " + c.target);
                break;
            case YOUTUBE:
                web("https://www.youtube.com/results?search_query=" + Uri.encode(c.target), "Searching YouTube for " + c.target);
                break;
            case NAVIGATE:
                web("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(c.target), "Directions to " + c.target);
                break;
            case ALARM:
                launch(new Intent(AlarmClock.ACTION_SET_ALARM)
                    .putExtra(AlarmClock.EXTRA_HOUR, c.hour)
                    .putExtra(AlarmClock.EXTRA_MINUTES, c.minute)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
                    String.format(Locale.getDefault(), "Alarm set for %02d:%02d", c.hour, c.minute));
                break;
            case TIMER:
                launch(new Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, c.seconds)
                    .putExtra(AlarmClock.EXTRA_MESSAGE, c.target)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true), "Timer started");
                break;
            case TORCH_ON: torch(true); break;
            case TORCH_OFF: torch(false); break;
            case VOLUME_UP: volume(AudioManager.ADJUST_RAISE, "Volume up"); break;
            case VOLUME_DOWN: volume(AudioManager.ADJUST_LOWER, "Volume down"); break;
            case BATTERY:
                BatteryManager b = (BatteryManager) getSystemService(BATTERY_SERVICE);
                say("Battery is at " + b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " percent");
                break;
            case TIME: say("It is " + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date())); break;
            case DATE: say("Today is " + DateFormat.getDateInstance(DateFormat.FULL).format(new Date())); break;
            case CAMERA: launch(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Opening camera"); break;
            case WIFI: launch(new Intent(Settings.ACTION_WIFI_SETTINGS), "Opening Wi-Fi settings"); break;
            case BLUETOOTH: launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Opening Bluetooth settings"); break;
            case SETTINGS: launch(new Intent(Settings.ACTION_SETTINGS), "Opening settings"); break;
            case HELP: append(EXAMPLES); say("Here is what I can do"); break;
            default: say("Sorry, I don't know that one yet. Say help to see examples.");
        }
    }

    private void openApp(String name) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String wanted = name.toLowerCase(Locale.ROOT).replace(" ", "");
        String best = null, bestLabel = null;
        for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
            String label = r.loadLabel(pm).toString();
            String key = label.toLowerCase(Locale.ROOT).replace(" ", "");
            if (key.equals(wanted)) { best = r.activityInfo.packageName; bestLabel = label; break; }
            if (best == null && key.contains(wanted)) { best = r.activityInfo.packageName; bestLabel = label; }
        }
        Intent i = best == null ? null : pm.getLaunchIntentForPackage(best);
        if (i == null) say("I couldn't find an app called " + name);
        else launch(i, "Opening " + bestLabel);
    }

    /** Opens the dialler or SMS app. The user presses the final call or send button. */
    private void contactAction(CommandParser.Command c) {
        String number;
        if (c.target.matches("\\+?[0-9 \\-]{3,}")) {
            number = c.target.replaceAll("[ \\-]", "");
        } else {
            if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                waitingForContacts = c;
                requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_CONTACTS);
                return;
            }
            List<String> numbers = new ArrayList<>();
            String matched = findContact(c.target, numbers);
            if (numbers.isEmpty()) { say("I couldn't find " + c.target + " in your contacts"); return; }
            number = numbers.get(0);
            append("Using " + matched + ": " + number);
        }
        if (c.type == CommandParser.Type.CALL) {
            launch(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)), "Press call to dial " + c.target);
        } else {
            launch(new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
                .putExtra("sms_body", c.body), "Check the message and press send");
        }
    }

    /** Prefers an exact name, then the first name that starts with what was said. */
    private String findContact(String name, List<String> out) {
        String[] cols = {ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER};
        String found = null, number = null;
        try (Cursor cur = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                cols, cols[0] + " LIKE ?", new String[]{name + "%"}, cols[0])) {
            while (cur != null && cur.moveToNext()) {
                boolean exact = cur.getString(0).equalsIgnoreCase(name);
                if (found == null || exact) { found = cur.getString(0); number = cur.getString(1); }
                if (exact) break;
            }
        }
        if (number != null) out.add(number);
        return found;
    }

    private void torch(boolean on) {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    cm.setTorchMode(id, on);
                    say(on ? "Flashlight on" : "Flashlight off");
                    return;
                }
            }
            say("This phone has no flashlight");
        } catch (Exception e) {
            say("I couldn't control the flashlight");
        }
    }

    private void volume(int direction, String reply) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        say(reply);
    }

    @Override public void onResults(Bundle results) {
        setListening(false);
        ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (heard != null && !heard.isEmpty()) handle(heard.get(0));
    }

    @Override public void onError(int error) {
        setListening(false);
        if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT)
            say("Voice recognition needs an internet connection right now.");
        else if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
            say("I didn't catch that. Tap the mic and try again.");
        else append("Voice error " + error + ". Tap the mic to retry.");
    }

    @Override public void onReadyForSpeech(Bundle params) { append("Listening…"); }
    @Override public void onBeginningOfSpeech() { }
    @Override public void onRmsChanged(float rms) { }
    @Override public void onBufferReceived(byte[] buffer) { }
    @Override public void onEndOfSpeech() { }
    @Override public void onPartialResults(Bundle partial) { }
    @Override public void onEvent(int type, Bundle params) { }

    @Override
    protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}

# Speed Up

A voice assistant for Android 8.0 and newer. Tap the mic and speak, or type a command.

## Get the APK (GitHub builds it)
1. Create an empty repository on GitHub.
2. In this folder:
       git init -b main
       git add .
       git commit -m "Speed Up 1.0"
       git remote add origin https://github.com/YOUR_NAME/speed-up.git
       git push -u origin main
3. Open the repository's Actions tab and wait for "Build APK" to finish.
4. Download the SpeedUp-apk artifact, unzip it, copy app-debug.apk to your phone and install it
   (allow "Install unknown apps" when asked).

You can also open this folder in Android Studio and press Run.

## Commands
Open <app> · Call <name or number> · Message <name> saying <text> · Set alarm for 6:30 am ·
Set a timer for 5 minutes · Remind me in 10 minutes to <task> · Turn on/off flashlight ·
Play <song> on YouTube · Search for <topic> · Navigate to <place> · Volume up/down ·
Battery · Time · Date · Open camera / Wi-Fi / Bluetooth / Settings · Help

## Notes
- Calls and messages open ready to go; you press the final button.
- Commands are understood in English.
- Speech recognition uses the phone's speech service (usually Google) and may need internet.

## Test the command logic
       javac -d /tmp/out app/src/main/java/com/speedup/assistant/CommandParser.java test/ParserTest.java
       java -cp /tmp/out ParserTest

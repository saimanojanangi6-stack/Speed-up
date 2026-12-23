import com.speedup.assistant.CommandParser;

public class ParserTest {
    static int fails, total;
    static void check(String in, String expected) {
        CommandParser.Command c = CommandParser.parse(in);
        String got = c.type + "|" + c.target + "|" + c.body + "|" + c.hour + ":" + c.minute + "|" + c.seconds;
        total++;
        if (!got.equals(expected)) { fails++; System.out.println("FAIL " + in + " -> " + got); }
    }
    public static void main(String[] args) {
        check("Open WhatsApp", "OPEN_APP|WhatsApp||0:0|0");
        check("hey speed up open the camera", "CAMERA|||0:0|0");
        check("please call Ravi Kumar", "CALL|Ravi Kumar||0:0|0");
        check("call 98765 43210", "CALL|98765 43210||0:0|0");
        check("Message Ravi saying I will be late", "MESSAGE|Ravi|I will be late|0:0|0");
        check("send a message to Amma that I reached", "MESSAGE|Amma|I reached|0:0|0");
        check("text Ravi see you soon", "MESSAGE|Ravi|see you soon|0:0|0");
        check("Set alarm for 6:30 a.m.", "ALARM|||6:30|0");
        check("set an alarm for 7 pm", "ALARM|||19:0|0");
        check("wake me up at 12 am", "ALARM|||0:0|0");
        check("set alarm for 630 p.m.", "ALARM|||18:30|0");
        check("set alarm for 27", "UNKNOWN|||0:0|0");
        check("set a timer for 5 minutes", "TIMER|Speed Up timer||0:0|300");
        check("timer for one hour", "TIMER|Speed Up timer||0:0|3600");
        check("remind me in 10 minutes to drink water", "TIMER|drink water||0:0|600");
        check("turn on the flashlight", "TORCH_ON|||0:0|0");
        check("torch off", "TORCH_OFF|||0:0|0");
        check("volume up", "VOLUME_UP|||0:0|0");
        check("what's my battery level", "BATTERY|||0:0|0");
        check("What time is it?", "TIME|||0:0|0");
        check("what is today's date", "DATE|||0:0|0");
        check("play lo-fi music on YouTube", "YOUTUBE|lo-fi music||0:0|0");
        check("search for DevOps roadmap", "SEARCH|DevOps roadmap||0:0|0");
        check("navigate to Guntur", "NAVIGATE|Guntur||0:0|0");
        check("open wifi settings", "WIFI|||0:0|0");
        check("open Google Maps app", "OPEN_APP|Google Maps||0:0|0");
        check("sing me a song", "UNKNOWN|||0:0|0");
        check("", "UNKNOWN|||0:0|0");
        System.out.println((total - fails) + "/" + total + " passed");
    }
}

import com.grishka.originmp.net.Connection;
import com.grishka.originmp.net.Packet;
import com.grishka.originmp.net.Protocol;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.HashSet;
import java.util.Set;

/**
 * Release check: one player who stops reading must not freeze the server for everyone else.
 *
 * "Slow" logs in and never reads again. "Fast" floods block edits, which the server relays to
 * Slow until Slow's socket buffers are full. Before the fix, the thread relaying them then blocked
 * forever, and with it Fast's edits, chat and the tick loop. Then "Watch" joins and checks that
 * the server still ticks and relays chat, and that Slow was dropped.
 * Run: java -cp originMultiplayer-<version>.jar StalledClientTest.java <port>
 */
public class StalledClientTest {
    static final int FLOOD = 1_000_000;
    static int failures;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    /** A raw socket client: the test writes to it directly, so the test itself never queues. */
    static Socket raw(int port, String name, int receiveBuffer) throws Exception {
        Socket s = new Socket();
        if (receiveBuffer > 0) s.setReceiveBufferSize(receiveBuffer);
        s.connect(new InetSocketAddress("127.0.0.1", port), 5000);
        DataOutputStream out = new DataOutputStream(s.getOutputStream());
        write(out, new Packet.Login(Protocol.VERSION, name));
        out.flush();
        return s;
    }

    static void write(DataOutputStream out, Packet p) throws Exception {
        out.writeByte(p.id());
        p.write(out);
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(args[0]);

        // Slow: logs in, then never reads
        Socket slow = raw(port, "Slow", 1024);

        // Fast: reads everything it is sent (so it is not stalled itself) and floods block edits
        Socket fast = raw(port, "Fast", 0);
        Thread drain = new Thread(() -> {
            byte[] buf = new byte[65536];
            try (InputStream in = fast.getInputStream()) {
                while (in.read(buf) >= 0) { }
            } catch (Exception ignored) { }
        }, "fast-drain");
        drain.setDaemon(true);
        drain.start();
        Thread.sleep(1000); // both logged in

        DataOutputStream fastOut = new DataOutputStream(new BufferedOutputStream(fast.getOutputStream(), 65536));
        Thread flood = new Thread(() -> {
            try {
                for (int i = 0; i < FLOOD; i++) write(fastOut, new Packet.SetBlock(3, 50, 3, i & 1));
                fastOut.flush();
            } catch (Exception e) {
                System.out.println("flood stopped: " + e);
            }
        }, "flood");
        flood.setDaemon(true);
        long start = System.currentTimeMillis();
        flood.start();
        flood.join(60_000);
        boolean floodDone = !flood.isAlive();
        check(floodDone, "the server kept reading Fast's " + FLOOD + " edits ("
            + (floodDone ? (System.currentTimeMillis() - start) + " ms" : "stuck after 60 s") + ")");
        if (!floodDone) {
            // The server is frozen: anything more would hang this test too
            System.out.println("1 FAILED: the server froze");
            System.exit(1);
        }
        Thread.sleep(2000); // let the server work through the edits it has read

        // Watch joins: the server must still answer, tick and relay chat
        Connection watch = new Connection(new Socket("127.0.0.1", port));
        watch.setReadTimeout(10_000);
        watch.send(new Packet.Login(Protocol.VERSION, "Watch"));
        boolean loggedIn = false, gotChat = false;
        Set<String> listed = null;
        long until = System.currentTimeMillis() + 20_000;
        try {
            while (System.currentTimeMillis() < until && !(gotChat && listed != null)) {
                Packet p = watch.read();
                if (p instanceof Packet.KeepAlive k) watch.send(k);
                if (p instanceof Packet.LoginOk) {
                    loggedIn = true;
                    write(fastOut, new Packet.Chat("still here"));
                    fastOut.flush();
                }
                if (p instanceof Packet.Chat c && c.text().equals("<Fast> still here")) gotChat = true;
                if (p instanceof Packet.PlayerList l) {
                    listed = new HashSet<>();
                    for (Packet.PlayerList.Entry e : l.players()) listed.add(e.name());
                }
            }
        } catch (SocketTimeoutException e) {
            System.out.println("Watch heard nothing for 10 s");
        }
        check(loggedIn, "a new player can still join");
        check(gotChat, "Fast's chat still reaches other players");
        check(listed != null, "the server still ticks (player list every 2 s)");
        check(listed != null && listed.contains("Fast") && !listed.contains("Slow"),
            "Slow, who stopped reading, was dropped; Fast was not: " + listed);

        slow.close();
        fast.close();
        watch.close();
        System.out.println(failures == 0 ? "STALLED CLIENT OK" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

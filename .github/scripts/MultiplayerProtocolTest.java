import com.grishka.originmp.net.Connection;
import com.grishka.originmp.net.Packet;
import com.grishka.originmp.net.Protocol;
import java.net.*;
import java.util.HashSet;
import java.util.Set;

/**
 * Release check for Origin Multiplayer: drives a running dedicated server with scripted clients
 * (login, refusals, movement, block edits, chat, player list, leaving, rejoining).
 * Run: java -cp originMultiplayer-1.0.1.jar MultiplayerProtocolTest.java <port>
 */
public class MultiplayerProtocolTest {
    static int port;
    static int failures;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    static Connection open() throws Exception {
        Connection c = new Connection(new Socket("127.0.0.1", port));
        c.setReadTimeout(5000);
        return c;
    }

    /** Reads until a packet of the given type arrives (skipping chat/lists/keepalives etc.). */
    @SuppressWarnings("unchecked")
    static <T extends Packet> T await(Connection c, Class<T> type) throws Exception {
        for (int i = 0; i < 200; i++) {
            Packet p = c.read();
            if (p instanceof Packet.KeepAlive k) c.send(k);
            if (type.isInstance(p)) return (T) p;
        }
        throw new AssertionError("no " + type.getSimpleName());
    }

    static Packet.Chat awaitChat(Connection c, String text) throws Exception {
        for (int i = 0; i < 200; i++) {
            Packet.Chat ch = await(c, Packet.Chat.class);
            if (ch.text().equals(text)) return ch;
        }
        throw new AssertionError("no chat " + text);
    }

    public static void main(String[] args) throws Exception {
        port = Integer.parseInt(args[0]);

        Connection a = open();
        a.send(new Packet.Login(Protocol.VERSION, "Alice"));
        Packet.LoginOk okA = await(a, Packet.LoginOk.class);
        byte[] world = Connection.gunzip(okA.world(), 256 * 256 * 64);
        check(okA.width() == 256 && okA.height() == 256 && okA.depth() == 64, "LoginOk carries the 256x256x64 size");
        check(world[(42 * 256 + 10) * 256 + 10] == 1 && world[(43 * 256 + 10) * 256 + 10] == 0, "world is terrain up to y=42, air above");

        Connection b = open();
        b.send(new Packet.Login(Protocol.VERSION, "Bob"));
        Packet.LoginOk okB = await(b, Packet.LoginOk.class);
        check(okB.playerId() != okA.playerId(), "players get different ids");
        Packet.PlayerAdd seenByB = await(b, Packet.PlayerAdd.class);
        check(seenByB.name().equals("Alice"), "Bob is told about Alice on join");
        Packet.PlayerAdd seenByA = await(a, Packet.PlayerAdd.class);
        check(seenByA.name().equals("Bob") && seenByA.playerId() == okB.playerId(), "Alice is told Bob joined");

        a.send(new Packet.Move(100.5F, 50F, 120.25F, 90F, -10F));
        Packet.PlayerMove m = await(b, Packet.PlayerMove.class);
        check(m.playerId() == okA.playerId() && m.x() == 100.5F && m.z() == 120.25F && m.yRot() == 90F, "Alice's move reaches Bob");

        a.send(new Packet.SetBlock(5, 43, 7, 4));
        Packet.SetBlock sb = await(b, Packet.SetBlock.class);
        check(sb.x() == 5 && sb.y() == 43 && sb.z() == 7 && sb.tile() == 4, "Alice's block edit reaches Bob");

        b.send(new Packet.Chat("  hello there  "));
        awaitChat(a, "<Bob> hello there");
        check(true, "chat is relayed to others, trimmed and prefixed");
        awaitChat(b, "<Bob> hello there");
        check(true, "chat echoes back to the sender");

        Packet.PlayerList list = await(a, Packet.PlayerList.class);
        Set<String> names = new HashSet<>();
        for (Packet.PlayerList.Entry e : list.players()) names.add(e.name());
        check(names.equals(Set.of("Alice", "Bob")), "player list has Alice and Bob: " + names);

        // Refusals
        Connection dup = open();
        dup.send(new Packet.Login(Protocol.VERSION, "alice"));
        Packet.Disconnect d1 = await(dup, Packet.Disconnect.class);
        check(d1.reason().contains("already playing"), "duplicate name refused: " + d1.reason());
        Connection old = open();
        old.send(new Packet.Login(Protocol.VERSION + 1, "Carol"));
        Packet.Disconnect d2 = await(old, Packet.Disconnect.class);
        check(d2.reason().startsWith("Wrong version"), "wrong protocol version refused: " + d2.reason());
        Connection bad = open();
        bad.send(new Packet.Login(Protocol.VERSION, "no spaces!"));
        Packet.Disconnect d3 = await(bad, Packet.Disconnect.class);
        check(d3.reason().startsWith("Names are"), "invalid name refused: " + d3.reason());
        Connection junk = open();
        junk.send(new Packet.Chat("not logged in"));
        Packet.Disconnect d4 = await(junk, Packet.Disconnect.class);
        check(d4.reason().equals("Expected login"), "packet before login refused");

        // Out of bounds edits are dropped, not relayed: send one bad then one good edit
        a.send(new Packet.SetBlock(999, 1, 1, 3));
        a.send(new Packet.SetBlock(1, 43, 1, 3));
        Packet.SetBlock sb2 = await(b, Packet.SetBlock.class);
        check(sb2.x() == 1, "out-of-bounds edit is not relayed");

        // Leaving
        b.send(new Packet.Disconnect("Quit"));
        Packet.PlayerRemove rm = await(a, Packet.PlayerRemove.class);
        check(rm.playerId() == okB.playerId(), "Bob leaving is announced");
        awaitChat(a, "Bob left the game");
        check(true, "leave message in chat");

        // A rejoining player gets the edited world
        Connection b2 = open();
        b2.send(new Packet.Login(Protocol.VERSION, "Bob"));
        Packet.LoginOk ok2 = await(b2, Packet.LoginOk.class);
        byte[] w2 = Connection.gunzip(ok2.world(), 256 * 256 * 64);
        check(w2[(43 * 256 + 7) * 256 + 5] == 4 && w2[(43 * 256 + 1) * 256 + 1] == 3, "rejoining player gets the edited world");
        check(true, "name is free again after leaving");

        a.close();
        b2.close();
        System.out.println(failures == 0 ? "ALL PASSED" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

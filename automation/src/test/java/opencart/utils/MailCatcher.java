package opencart.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny local SMTP server (like Mailpit) that accepts every e-mail OpenCart sends
 * and keeps it in memory, so tests can check reset links and order confirmations.
 * Every e-mail is also saved as an .eml file in target/mailbox/.
 * Started once per run by BaseTest; OpenCart's SMTP host must be 127.0.0.1, port 1025.
 */
public final class MailCatcher {

    public static final class Mail {
        public final String to;
        public final String subject;
        public final String body;

        Mail(String to, String subject, String body) {
            this.to = to;
            this.subject = subject;
            this.body = body;
        }
    }

    private static final List<Mail> MAILS = new ArrayList<>();
    private static ServerSocket server;

    private MailCatcher() { }

    /**
     * Run this class on its own (right-click > Run 'MailCatcher.main()') while you test MANUALLY,
     * so registration and checkout e-mails have somewhere to go. Stop it before running the test suite
     * (the suite starts its own catcher on the same port).
     */
    public static void main(String[] args) throws InterruptedException {
        start(args.length > 0 ? Integer.parseInt(args[0]) : 1025);
        System.out.println("[MailCatcher] e-mails are saved in target/mailbox/ - press Stop to quit");
        Thread.currentThread().join();
    }

    public static synchronized void start(int port) {
        if (server != null) return;
        try {
            server = new ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"));
        } catch (IOException e) {
            System.out.println("[MailCatcher] port " + port + " busy (another catcher running?) - e-mail checks may fail: " + e.getMessage());
            return;
        }
        Thread t = new Thread(() -> {
            while (!server.isClosed()) {
                try {
                    Socket s = server.accept();
                    Thread h = new Thread(() -> handle(s));
                    h.setDaemon(true);
                    h.start();
                } catch (IOException ignored) {
                    // server closed
                }
            }
        }, "mail-catcher");
        t.setDaemon(true);
        t.start();
        System.out.println("[MailCatcher] listening on 127.0.0.1:" + port);
    }

    private static void handle(Socket socket) {
        try (socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            send(out, "220 localhost QA mail catcher");
            String to = "";
            String line;
            while ((line = in.readLine()) != null) {
                String cmd = line.toUpperCase(Locale.ROOT);
                if (cmd.startsWith("EHLO")) {
                    send(out, "250-localhost");
                    send(out, "250 AUTH LOGIN PLAIN");
                } else if (cmd.startsWith("HELO")) {
                    send(out, "250 localhost");
                } else if (cmd.startsWith("AUTH LOGIN")) {
                    send(out, "334 VXNlcm5hbWU6");
                    in.readLine();
                    send(out, "334 UGFzc3dvcmQ6");
                    in.readLine();
                    send(out, "235 Authentication successful");
                } else if (cmd.startsWith("AUTH")) {
                    send(out, "235 Authentication successful");
                } else if (cmd.startsWith("MAIL FROM")) {
                    send(out, "250 OK");
                } else if (cmd.startsWith("RCPT TO")) {
                    to += line.substring(line.indexOf(':') + 1).replaceAll("[<>\\s]", "") + " ";
                    send(out, "250 OK");
                } else if (cmd.startsWith("DATA")) {
                    send(out, "354 End data with <CR><LF>.<CR><LF>");
                    StringBuilder data = new StringBuilder();
                    while ((line = in.readLine()) != null && !line.equals(".")) {
                        data.append(line.startsWith("..") ? line.substring(1) : line).append("\n");
                    }
                    store(to.trim(), data.toString());
                    to = "";
                    send(out, "250 OK queued");
                } else if (cmd.startsWith("QUIT")) {
                    send(out, "221 Bye");
                    break;
                } else {
                    send(out, "250 OK");
                }
            }
        } catch (IOException ignored) {
            // client closed the connection
        }
    }

    private static void send(PrintWriter out, String s) {
        out.print(s + "\r\n");
        out.flush();
    }

    private static void store(String to, String raw) {
        String subject = header(raw, "Subject");
        String body = raw;
        // OpenCart sends base64 or quoted-printable parts: decode what we can so tests can read links
        Matcher b64 = Pattern.compile("Content-Transfer-Encoding: base64\\s*\\n\\s*\\n([A-Za-z0-9+/=\\n]+)").matcher(raw);
        StringBuilder decoded = new StringBuilder();
        while (b64.find()) {
            try {
                decoded.append(new String(java.util.Base64.getMimeDecoder().decode(b64.group(1)), StandardCharsets.UTF_8));
            } catch (IllegalArgumentException ignored) {
                // not base64
            }
        }
        if (decoded.length() > 0) body = decoded.toString();
        body = body.replace("=\n", "").replace("=3D", "=");
        synchronized (MAILS) {
            MAILS.add(new Mail(to, subject, body));
        }
        try {
            Path dir = Path.of("target", "mailbox");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(System.currentTimeMillis() + ".eml"), raw);
        } catch (IOException ignored) {
            // saving a copy is optional
        }
    }

    private static String header(String raw, String name) {
        Matcher m = Pattern.compile("(?im)^" + name + ":\\s*(.+)$").matcher(raw);
        if (!m.find()) return "";
        String v = m.group(1).trim();
        Matcher enc = Pattern.compile("=\\?[^?]+\\?([BbQq])\\?([^?]*)\\?=").matcher(v);
        StringBuilder sb = new StringBuilder();
        while (enc.find()) {
            String text = enc.group(2);
            text = enc.group(1).equalsIgnoreCase("B")
                    ? new String(java.util.Base64.getDecoder().decode(text), StandardCharsets.UTF_8)
                    : text.replace('_', ' ');
            enc.appendReplacement(sb, Matcher.quoteReplacement(text));
        }
        enc.appendTail(sb);
        return sb.toString();
    }

    /** Waits up to timeoutSeconds for the newest e-mail to the address whose subject contains the text. */
    public static Mail waitForMail(String to, String subjectContains, int timeoutSeconds) {
        long end = System.currentTimeMillis() + timeoutSeconds * 1000L;
        while (System.currentTimeMillis() < end) {
            synchronized (MAILS) {
                for (int i = MAILS.size() - 1; i >= 0; i--) {
                    Mail m = MAILS.get(i);
                    if (m.to.toLowerCase(Locale.ROOT).contains(to.toLowerCase(Locale.ROOT))
                            && m.subject.toLowerCase(Locale.ROOT).contains(subjectContains.toLowerCase(Locale.ROOT))) {
                        return m;
                    }
                }
            }
            sleep(500);
        }
        return null;
    }

    public static int count(String to) {
        synchronized (MAILS) {
            return (int) MAILS.stream().filter(m -> m.to.toLowerCase(Locale.ROOT).contains(to.toLowerCase(Locale.ROOT))).count();
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

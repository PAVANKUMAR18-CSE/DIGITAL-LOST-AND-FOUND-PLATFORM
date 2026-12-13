package app;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Main {
    static final String PYTHON = System.getenv().getOrDefault("PYTHON", "python3");
    static final String[] CATEGORIES = {"Electronics", "Documents", "Accessories", "Books", "Other"};

    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        backend("list"); // Create database and check Python before serving.
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", Main::handle);
        server.start();
        System.out.println("Digital Lost & Found: http://127.0.0.1:" + port);
    }

    static List<String[]> backend(String... args) throws Exception {
        List<String> command = new ArrayList<>(List.of(PYTHON, "python/backend.py"));
        command.addAll(Arrays.asList(args));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.waitFor() != 0) throw new IOException(output.trim());
        List<String[]> rows = new ArrayList<>();
        for (String line : output.split("\\R")) {
            if (line.isEmpty()) continue;
            String[] fields = line.split("\\t", -1);
            for (int i = 0; i < fields.length; i++)
                fields[i] = new String(Base64.getDecoder().decode(fields[i]), StandardCharsets.UTF_8);
            rows.add(fields);
        }
        return rows;
    }

    static Map<String, String> parse(String data) {
        Map<String, String> result = new HashMap<>();
        if (data == null) return result;
        for (String pair : data.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        return result;
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    static void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            if (method.equals("POST") && (path.equals("/report") || path.equals("/resolve"))) {
                byte[] body = ex.getRequestBody().readNBytes(16001);
                if (body.length > 16000) { send(ex, 413, "Request too large"); return; }
                Map<String, String> data = parse(new String(body, StandardCharsets.UTF_8));
                if (path.equals("/report")) {
                    backend("add", data.getOrDefault("kind", ""), data.getOrDefault("title", ""), data.getOrDefault("category", ""), data.getOrDefault("location", ""), data.getOrDefault("description", ""));
                } else {
                    backend("resolve", String.valueOf(Integer.parseInt(data.getOrDefault("id", "0"))));
                }
                ex.getResponseHeaders().set("Location", "/");
                ex.sendResponseHeaders(303, -1); ex.close(); return;
            }
            if (method.equals("GET") && path.equals("/")) {
                send(ex, 200, page(backend("list"), false));
            } else if (method.equals("GET") && path.equals("/matches")) {
                String id = String.valueOf(Integer.parseInt(parse(ex.getRequestURI().getRawQuery()).getOrDefault("id", "0")));
                send(ex, 200, page(backend("matches", id), true));
            } else send(ex, 404, "Not found");
        } catch (Exception e) {
            System.err.println(e.getMessage());
            send(ex, 400, "<h1>Unable to complete request</h1><p>Check your input and try again.</p><a href='/'>Return home</a>");
        }
    }

    static void send(HttpExchange ex, int status, String html) throws IOException {
        byte[] data = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(data); }
    }

    static String page(List<String[]> items, boolean matches) {
        StringBuilder html = new StringBuilder("""
            <!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Campus Lost & Found</title>
            <style>
            *{box-sizing:border-box}body{margin:0;background:#f4f6fa;color:#17243a;font:16px system-ui,sans-serif}header{background:#17243a;color:white;padding:30px 6%}header h1{margin:0;font-size:30px}header p{margin:8px 0 0;color:#c9d6e8}main{max-width:1050px;margin:auto;padding:24px 16px}section,article{background:white;border:1px solid #dde4ed;border-radius:14px;padding:20px;margin-bottom:16px}form.report{display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:12px}label{display:grid;gap:5px;font-weight:600}input,select,textarea,button{font:inherit;padding:10px;border:1px solid #c4d0df;border-radius:8px;width:100%}textarea{min-height:70px}button,.action{background:#2459bb;color:white;border:0;font-weight:600;cursor:pointer;text-decoration:none;display:inline-block;padding:10px 14px;border-radius:8px;width:auto}a{color:#2459bb}h2{margin-top:0}article h3{margin:10px 0}article p{overflow-wrap:anywhere;white-space:pre-wrap}.tag{display:inline-block;background:#e8eefb;padding:5px 10px;border-radius:20px;font-size:13px;font-weight:700}.muted{color:#526179}.actions{display:flex;gap:10px;flex-wrap:wrap}.actions form{margin:0}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:12px}.grid article{margin:0}.wide{grid-column:1/-1}footer{padding:20px;text-align:center;color:#526179}
            </style></head><body><header><h1>Campus Lost &amp; Found</h1><p>Report an item. Discover possible matches. Reconnect belongings with owners.</p></header><main>
            """);
        if (!matches) {
            html.append("<section><h2>Report an item</h2><form class='report' action='/report' method='post'><label>Report type<select name='kind'><option>LOST</option><option>FOUND</option></select></label><label>Item name<input name='title' maxlength='100' required placeholder='e.g. Black wallet'></label><label>Category<select name='category'>");
            for (String category : CATEGORIES) html.append("<option>").append(category).append("</option>");
            html.append("</select></label><label>Location<input name='location' maxlength='120' required placeholder='e.g. Library'></label><label class='wide'>Description<textarea name='description' maxlength='500' placeholder='Color, identifying features, etc. Avoid private information.'></textarea></label><div class='wide'><button>Submit report</button></div></form></section><h2>All reports</h2>");
        } else html.append("<p><a href='/'>← Back to all reports</a></p><h2>Possible matches</h2><p class='muted'>Scores compare item names, categories, locations and descriptions. Verify ownership before returning an item.</p>");
        if (items.isEmpty()) html.append("<section>No reports or matches found.</section>");
        html.append("<div class='grid'>");
        for (String[] item : items) {
            html.append("<article><span class='tag'>").append(escape(item[1])).append(" · ").append(escape(item[6])).append("</span>");
            if (matches) html.append(" <span class='tag'>").append(escape(item[8])).append("% match score</span>");
            html.append("<h3>").append(escape(item[2])).append("</h3><p class='muted'>").append(escape(item[3])).append(" · ").append(escape(item[4])).append("</p><p>").append(escape(item[5])).append("</p><small class='muted'>Report #").append(escape(item[0])).append(" · ").append(escape(item[7])).append(" UTC</small>");
            if (item[6].equals("OPEN") && !matches) html.append("<p></p><div class='actions'><a class='action' href='/matches?id=").append(escape(item[0])).append("'>Find matches</a><form action='/resolve' method='post'><input type='hidden' name='id' value='").append(escape(item[0])).append("'><button>Mark resolved</button></form></div>");
            html.append("</article>");
        }
        return html.append("</div></main><footer>Local demonstration · Java + SQLite + Python</footer></body></html>").toString();
    }
}

package com.stresstester.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.MapType;
import com.stresstester.StressTester;
import com.stresstester.model.TestCase;
import com.stresstester.model.TestCase.InputType;
import com.stresstester.model.TestCase.Status;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;

import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class WebServer {

    private final int port;
    private final ObjectMapper json = new ObjectMapper();
    private final MapType mapType;

    private final List<TestCase> results  = Collections.synchronizedList(new ArrayList<>());
    private final AtomicBoolean  running  = new AtomicBoolean(false);
    private volatile StressTester currentTester;
    private volatile Future<?>    currentTask;
    private volatile String       lastError = null;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public WebServer(int port) {
        this.port = port;
        this.mapType = json.getTypeFactory()
            .constructMapType(LinkedHashMap.class, String.class, Object.class);
    }

    public void start() {
        Javalin app = Javalin.create(config ->
            config.staticFiles.add("/public", Location.CLASSPATH)
        );

        app.get("/",                     ctx -> ctx.redirect("/index.html"));
        app.post("/api/run",             this::handleRun);
        app.get("/api/results",          this::handleResults);
        app.get("/api/status",           this::handleStatus);
        app.post("/api/stop",            this::handleStop);
        app.get("/api/workspace/failed", this::handleFailed);
        app.get("/api/debug",            this::handleDebug);

        app.start(port);
    }

    // ── POST /api/run ─────────────────────────────────────────────────────────

    private void handleRun(Context ctx) throws Exception {
        if (running.get()) {
            ctx.status(409).result("A test is already running.");
            return;
        }

        Map<String, Object> body = json.readValue(ctx.body(), mapType);

        String brutePath = str(body, "brutePath", "");
        String optPath   = str(body, "optPath",   "");
        String typeStr   = str(body, "inputType", "ARRAY");
        int testCount    = num(body, "testCount",  100);

        if (brutePath.isEmpty()) { ctx.status(400).result("brutePath is missing.");  return; }
        if (optPath.isEmpty())   { ctx.status(400).result("optPath is missing.");    return; }

        File bruteFile = new File(brutePath);
        File optFile   = new File(optPath);

        // Print exactly what the server sees — visible in IntelliJ console
        System.out.println("=== RUN REQUESTED ===");
        System.out.println("Brute path : " + brutePath);
        System.out.println("Opt path   : " + optPath);
        System.out.println("Brute exists: " + bruteFile.isFile());
        System.out.println("Opt exists  : " + optFile.isFile());
        System.out.println("Brute last modified: " + new java.util.Date(bruteFile.lastModified()));
        System.out.println("Opt   last modified: " + new java.util.Date(optFile.lastModified()));

        if (!bruteFile.isFile()) { ctx.status(400).result("File not found: " + brutePath); return; }
        if (!optFile.isFile())   { ctx.status(400).result("File not found: " + optPath);   return; }

        InputType type;
        try { type = InputType.valueOf(typeStr.toUpperCase()); }
        catch (Exception e) { ctx.status(400).result("Unknown input type: " + typeStr); return; }

        results.clear();
        lastError = null;
        running.set(true);

        final InputType finalType  = type;
        final int       finalCount = testCount;
        currentTask = executor.submit(() -> {
            try {
                currentTester = new StressTester(bruteFile, optFile, finalType, finalCount);
                currentTester.run(tc -> results.add(tc));
            } catch (Exception e) {
                lastError = e.getMessage();
                System.out.println("RUN ERROR: " + e.getMessage());
                e.printStackTrace();
            } finally {
                running.set(false);
            }
        });

        ctx.status(200).result("started");
    }

    // ── GET /api/debug ────────────────────────────────────────────────────────
    // Visit http://localhost:7000/api/debug in browser to see file contents

    private void handleDebug(Context ctx) throws Exception {
        String brutePath = ctx.queryParam("brute");
        String optPath   = ctx.queryParam("opt");
        if (brutePath == null || optPath == null) {
            ctx.result("Usage: /api/debug?brute=PATH&opt=PATH");
            return;
        }
        File bf = new File(brutePath);
        File of = new File(optPath);
        StringBuilder sb = new StringBuilder();
        sb.append("=== BRUTE FILE (").append(brutePath).append(") ===\n");
        sb.append(bf.isFile() ? Files.readString(bf.toPath()) : "FILE NOT FOUND").append("\n\n");
        sb.append("=== OPT FILE (").append(optPath).append(") ===\n");
        sb.append(of.isFile() ? Files.readString(of.toPath()) : "FILE NOT FOUND");
        ctx.result(sb.toString());
    }

    // ── GET /api/results ──────────────────────────────────────────────────────

    private void handleResults(Context ctx) throws Exception {
        int from = 0;
        String fromParam = ctx.queryParam("from");
        if (fromParam != null) {
            try { from = Integer.parseInt(fromParam); } catch (NumberFormatException ignored) {}
        }

        List<Map<String, Object>> slice = new ArrayList<>();
        synchronized (results) {
            for (int i = from; i < results.size(); i++) {
                TestCase tc = results.get(i);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id",           tc.getId());
                m.put("status",       tc.getStatus().name());
                m.put("input",        tc.getInput());
                m.put("bruteOutput",  tc.getBruteOutput()     != null ? tc.getBruteOutput()     : "");
                m.put("optOutput",    tc.getOptimizedOutput() != null ? tc.getOptimizedOutput() : "");
                m.put("errorMessage", tc.getErrorMessage()    != null ? tc.getErrorMessage()    : "");
                slice.add(m);
            }
        }
        ctx.json(slice);
    }

    // ── GET /api/status ───────────────────────────────────────────────────────

    private void handleStatus(Context ctx) throws Exception {
        long pass = results.stream().filter(t -> t.getStatus() == Status.PASS).count();
        long fail = results.stream().filter(t -> t.getStatus() == Status.FAIL).count();
        long err  = results.stream().filter(t -> t.getStatus() == Status.ERROR).count();

        Map<String, Object> s = new LinkedHashMap<>();
        s.put("running",   running.get());
        s.put("total",     results.size());
        s.put("pass",      pass);
        s.put("fail",      fail);
        s.put("error",     err);
        s.put("lastError", lastError);
        ctx.json(s);
    }

    // ── POST /api/stop ────────────────────────────────────────────────────────

    private void handleStop(Context ctx) {
        if (currentTester != null) currentTester.requestStop();
        running.set(false);
        ctx.result("stopped");
    }

    // ── GET /api/workspace/failed ─────────────────────────────────────────────

    private void handleFailed(Context ctx) throws Exception {
        File f = new File("stress_workspace/failed_cases.txt");
        if (!f.exists()) { ctx.result("No failures recorded yet."); return; }
        ctx.result(Files.readString(f.toPath()));
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private static String str(Map<String, Object> m, String key, String def) {
        Object v = m.get(key);
        return v != null ? v.toString().trim() : def;
    }

    private static int num(Map<String, Object> m, String key, int def) {
        Object v = m.get(key);
        if (v instanceof Number) return ((Number) v).intValue();
        if (v != null) {
            try { return Integer.parseInt(v.toString().trim()); } catch (NumberFormatException ignored) {}
        }
        return def;
    }
}

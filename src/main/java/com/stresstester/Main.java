package com.stresstester;

import com.stresstester.web.WebServer;

/**
 * Entry point — starts the Javalin web server and opens the browser.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        WebServer server = new WebServer(7000);
        server.start();

        System.out.println("─────────────────────────────────────────");
        System.out.println("  Stress Tester running at:");
        System.out.println("  http://localhost:7000");
        System.out.println("  Press Ctrl+C to stop.");
        System.out.println("─────────────────────────────────────────");

        // Auto-open browser
        try {
            String os = System.getProperty("os.name").toLowerCase();
            Runtime rt = Runtime.getRuntime();
            if (os.contains("win"))       rt.exec("rundll32 url.dll,FileProtocolHandler http://localhost:7000");
            else if (os.contains("mac"))  rt.exec("open http://localhost:7000");
            else                          rt.exec("xdg-open http://localhost:7000");
        } catch (Exception ignored) {}
    }
}

package com.lawfirm.web;

import com.lawfirm.store.DataStore;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Entry point for the local web server.
 * Usage: java -cp out com.lawfirm.web.WebMain [port] [data-dir]
 */
public class WebMain {
    public static void main(String[] args) {
        int port = 8080;
        Path dataDir = Paths.get("data");

        for (String arg : args) {
            try {
                port = Integer.parseInt(arg);
            } catch (NumberFormatException e) {
                dataDir = Paths.get(arg);
            }
        }

        try {
            DataStore store = DataStore.open(dataDir);
            WebServer server = new WebServer(store, port);
            server.start();

            System.out.println("=================================================");
            System.out.println("  BRIEF - Client Management System for Lawyers");
            System.out.println("  Web UI is running locally at:");
            System.out.println("  👉 http://localhost:" + port);
            System.out.println("=================================================");
            System.out.println("  Press Ctrl+C to stop the server.");

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down server and saving data...");
                store.save();
                server.stop();
            }));

        } catch (IOException e) {
            System.err.println("Failed to start web server: " + e.getMessage());
            System.exit(1);
        }
    }
}

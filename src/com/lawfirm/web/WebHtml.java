package com.lawfirm.web;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Loads the web UI frontend HTML from the web/ folder.
 */
public class WebHtml {

    public static String getIndexHtml() {
        Path path = Paths.get("web", "index.html");
        if (Files.exists(path)) {
            try {
                return Files.readString(path);
            } catch (IOException ignored) {}
        }
        return "<!DOCTYPE html><html><body><h1>BRIEF Legal Management</h1><p>Web frontend missing at web/index.html.</p></body></html>";
    }
}

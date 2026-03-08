package com.autorepair;

import com.autorepair.web.WebServer;

import java.awt.Desktop;
import java.net.URI;

/**
 * Entry point: starts local web server and opens browser.
 * Fully offline; data directory is configurable via -Dvehicle.repair.data.dir
 */
public class Main {

    public static void main(String[] args) {
        WebServer server = new WebServer();
        server.start();

        int port = WebServer.getPort();
        String url = "http://localhost:" + port + "/";

        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception e) {
            System.err.println("Could not open browser. Open manually: " + url);
        }

        System.out.println("Vehicle Repair Tracker running at " + url);
        System.out.println("Data directory: " + AppConfig.getDataDirectory().toAbsolutePath());
        System.out.println("Press Ctrl+C to stop.");
    }
}

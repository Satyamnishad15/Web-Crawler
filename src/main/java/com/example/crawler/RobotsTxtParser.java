package com.example.crawler;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class RobotsTxtParser {
    private final Map<String, Set<String>> disallowedPaths = new HashMap<>();
    private String userAgent;

    public RobotsTxtParser(String userAgent) {
        this.userAgent = userAgent;
    }

    public void fetchAndParse(String baseUrl) throws IOException {
        String robotsUrl = baseUrl + "/robots.txt";
        HttpURLConnection connection = (HttpURLConnection) new URL(robotsUrl).openConnection();
        connection.setRequestMethod("GET");

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
            String line;
            Set<String> currentDisallowed = null;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("User-agent:")) {
                    String agent = line.substring(11).trim();
                    if (agent.equals("*") || agent.equals(userAgent)) {
                        currentDisallowed = new HashSet<>();
                        disallowedPaths.put(userAgent, currentDisallowed);
                    } else {
                        currentDisallowed = disallowedPaths.get(agent);
                    }
                } else if (line.startsWith("Disallow:") && currentDisallowed != null) {
                    String path = line.substring(10).trim();
                    currentDisallowed.add(path);
                }
            }
        }
    }

    public boolean isAllowed(String url) {
        URI uri = URI.create(url).normalize();
        String path = uri.getPath();

        for (String disallowedPath : disallowedPaths.getOrDefault(userAgent, Set.of())) {
            if (path.startsWith(disallowedPath)) {
                return false;
            }
        }
        return true;
    }

}

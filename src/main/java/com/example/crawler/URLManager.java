package com.example.crawler;

import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;
import java.net.URI;
import java.net.URISyntaxException;

public class URLManager {
    private PriorityQueue<UrlDepthPair> urlQueue;
    private Set<String> visitedUrls = new HashSet<>();

    public URLManager() {
        this.urlQueue = new PriorityQueue<>(Comparator.comparingInt(pair -> pair.depth));
    }

    public void addUrl(String url, int depth) {
        try {
            URI uri = new URI(url).normalize();
            String normalizedUrl = uri.toString();
            if (!visitedUrls.contains(normalizedUrl)) {
                urlQueue.add(new UrlDepthPair(normalizedUrl, depth));
            }
        } catch (URISyntaxException e) {
            System.err.println("Invalid URL: " + url);
        }
    }

    public UrlDepthPair getNextUrl() {
        return urlQueue.poll();
    }

    public void markAsVisited(String url) {
        visitedUrls.add(url);
        if (visitedUrls.size() > 10000) { // Arbitrary limit to prevent memory overflow
            visitedUrls.clear(); // Clear old entries
        }
    }

    public boolean hasNext() {
        return !urlQueue.isEmpty();
    }

    public int getVisitedUrlsCount() {
        return visitedUrls.size();
    }

    public boolean isVisited(String url) {
        return visitedUrls.contains(url);
    }

    public static class UrlDepthPair {
        public String url;
        public int depth;

        public UrlDepthPair(String url, int depth) {
            this.url = url;
            this.depth = depth;
        }
    }
}

package com.example.crawler;

import java.io.*;
import java.net.URL;
import java.nio.file.Paths;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.net.ssl.HttpsURLConnection;
import java.security.cert.X509Certificate;
import java.security.NoSuchAlgorithmException;
import java.security.KeyManagementException;



public class WebCrawler {
    private static final Logger logger = Logger.getLogger(WebCrawler.class.getName());

    private PageFetcher pageFetcher = new PageFetcher();
    private LinkExtractor linkExtractor = new LinkExtractor();
    private URLManager urlManager = new URLManager();
    private RobotsTxtParser robotsTxtParser;

    private int maxDepth = 3;
    private int crawledPagesCount = 0;
    private int failedPagesCount = 0;

    public void startCrawling(String startUrl) {
        // My own user-agent, passed to robots.txt
        robotsTxtParser = new RobotsTxtParser("MyWebCrawler/1.0");

        // To load robots.txt file
        try {
            robotsTxtParser.fetchAndParse(getBaseUrl(startUrl));
        } catch (IOException e) {
            logger.log(Level.WARNING, "Failed to parse robots.txt for " + startUrl, e);
        }

        urlManager.addUrl(startUrl, 0);

        while (urlManager.hasNext() && crawledPagesCount < 1000 ) {
            // Checking if the depth doesn't exceed maximum depth
            URLManager.UrlDepthPair current = urlManager.getNextUrl();
            if (current.depth > maxDepth) {
                continue;
            }

            // Don't access routes blocked by robots.txt
            if (!robotsTxtParser.isAllowed(current.url)) {
                logger.warning("Blocked by robots.txt: " + current.url);
                failedPagesCount++;
                urlManager.markAsVisited(current.url);
                continue;
            }
            if (!urlManager.hasNext()) {
                logger.info("No more URLs in the queue. Crawling completed.");
            }
                try {
                if (fetchAndProcessPage(current.url, current.depth)) {
                    crawledPagesCount++;
                    logger.info("Crawled: " + current.url + " at depth " + current.depth);
                }
            } catch (Exception e) {
                failedPagesCount++;
                logger.log(Level.WARNING, "Failed to crawl: " + current.url, e);
            }

            urlManager.markAsVisited(current.url);
        }

        printStatistics();
    }

    private void configureSSL() {
        try {
            // Create a trust manager that does not validate certificate chains
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                            return null;
                        }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {
                        }
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {
                        }
                    }
            };
            SSLContext sc = SSLContext.getInstance("SSL");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());


            HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            logger.log(Level.SEVERE, "Failed to configure SSL", e);
        }
    }


    private boolean fetchAndProcessPage(String url, int depth) {
        int maxRetries = 3;
        int backoffTime = 1000; // Initial backoff in ms
        boolean success = false;

        if (url == null || url.isEmpty()) {
            logger.severe("The URL is null or empty, skipping this URL.");
            return false;
        }

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                // Fetch page content
                String pageContent = pageFetcher.fetchPage(url);
                saveToFile(url, pageContent);

                // Extract links from the page
                Set<String> links = linkExtractor.extractLinks(pageContent, url);
                logger.info("Links found on " + url + ": " + links);

                // Process each link
                for (String link : links) {
                    if (!urlManager.isVisited(link) && robotsTxtParser.isAllowed(link)) {
                        if (link.endsWith(".pdf")) {
                            saveBinaryFile(link, "pdfs/");
                        } else if (link.matches(".+\\.(jpg|jpeg|png|gif|bmp)$")) {
                            saveBinaryFile(link, "images/");
                        } else if (link.matches(".+\\.(mp4|webm|avi)$")) {
                            saveBinaryFile(link, "videos/");
                        } else {
                            urlManager.addUrl(link, depth + 1);
                        }
                    }
                }

                success = true;
                break; // Exit retry loop on success
            } catch (IOException e) {
                logger.log(Level.WARNING, "Attempt " + attempt + " failed for: " + url, e);

                // Apply exponential backoff
                try {
                    Thread.sleep(backoffTime * attempt);
                } catch (InterruptedException ignored) {
                }
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Unexpected error while processing page: " + url, e);
                break; // Exit on non-recoverable error
            }
        }

        return success;
    }



    private synchronized void saveToFile(String url, String content) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("crawled_data4.html", true))) {
            writer.write("URL: " + url);
            writer.newLine();
            writer.write("Content: ");
            writer.newLine();
            writer.write(content);
            writer.newLine();
            writer.write("-----------------------------------");
            writer.newLine();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "IOException while saving to file", e);
        }
    }


    private void saveBinaryFile(String fileUrl, String directoryPath) {
        int maxRetries = 3;
        int attempts = 0;
        boolean success = false;

        while (attempts < maxRetries && !success) {
            attempts++;
            try {
                URL url = new URL(fileUrl);
                String fileName = Paths.get(url.getPath()).getFileName().toString();
                File directory = new File(directoryPath);

                if (!directory.exists()) {
                    directory.mkdirs();
                }

                File outputFile = new File(directory, fileName);
                try (InputStream in = url.openStream();
                     OutputStream out = new FileOutputStream(outputFile)) {
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                    }
                }

                logger.info("Saved file: " + outputFile.getAbsolutePath());
                success = true;  // File saved successfully
            } catch (Exception e) {
                logger.log(Level.WARNING, "Attempt " + attempts + " failed for file: " + fileUrl, e);
                if (attempts >= maxRetries) {
                    logger.log(Level.SEVERE, "Failed to save file after " + maxRetries + " attempts: " + fileUrl);
                }
            }
        }
    }


    private String getFileName(String url) {
        return url.substring(url.lastIndexOf('/') + 1);
    }

    private void printStatistics() {
        logger.info("Crawl Completed.");
        logger.info("Total Pages Crawled: " + crawledPagesCount);
        logger.info("Total Failed Pages: " + failedPagesCount);
        logger.info("Unique Links Found: " + urlManager.getVisitedUrlsCount());
    }

    private String getBaseUrl(String url) {
        if (url == null || url.length() == 0) {
            throw new IllegalArgumentException("URL cannot be null or empty");
        }

        // Finding position of ://
        int protocolEndIndex = url.indexOf("://");
        if (protocolEndIndex == -1) {
            throw new IllegalArgumentException("Invalid URL format: " + url);
        }

        // Now find the next '/' after the protocol
        int pathStartIndex = url.indexOf('/', protocolEndIndex + 3);
        if (pathStartIndex == -1) {
            // If there is no path, return the base URL up to the protocol
            return url;
        }

        // Base URL
        return url.substring(0, pathStartIndex);
    }


    public static void main(String[] args) {
        WebCrawler crawler = new WebCrawler();
        crawler.configureSSL();
        crawler.startCrawling("https://www.openstreetmap.org/");
    }
}

//Faced error in implementing additional feature of Selenium browser it requires chrome driver which are setting up correctly
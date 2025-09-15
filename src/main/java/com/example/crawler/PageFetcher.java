package com.example.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;

public class PageFetcher {
    public String fetchPage(String url) throws IOException {
        Document doc = Jsoup.connect(url).timeout(10000).get();
        return doc.outerHtml();
    }
}

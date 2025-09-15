package com.example.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.HashSet;
import java.util.Set;

public class LinkExtractor {

    public Set<String> extractLinks(String pageContent, String baseUrl) {
        Set<String> links = new HashSet<>();
        Set<String> pdfLinks = new HashSet<>();
        Set<String> imageLinks = new HashSet<>();
        Set<String> videoLinks = new HashSet<>();

        Document doc = Jsoup.parse(pageContent);
        Elements anchorTags = doc.select("a[href]");
        Elements mediaTags = doc.select("[src]");

        for (Element element : anchorTags) {
            String link = element.attr("abs:href");

            if (link.endsWith(".pdf")) {
                pdfLinks.add(link);
            } else if (link.matches(".+\\.(jpg|jpeg|png|gif|bmp)$")) {
                imageLinks.add(link);
            } else if (link.matches(".+\\.(mp4|webm|avi)$")) {
                videoLinks.add(link);
            } else {
                links.add(link);
            }
        }

        for (Element media : mediaTags) {
            String src = media.attr("abs:src");

            if (src.matches(".+\\.(jpg|jpeg|png|gif|bmp)$")) {
                imageLinks.add(src);
            } else if (src.matches(".+\\.(mp4|webm|avi)$")) {
                videoLinks.add(src);
            }
        }

        System.out.println("General Links: " + links);
        System.out.println("PDF Links: " + pdfLinks);
        System.out.println("Image Links: " + imageLinks);
        System.out.println("Video Links: " + videoLinks);

        links.addAll(pdfLinks);
        links.addAll(imageLinks);
        links.addAll(videoLinks);
        return links;
    }
}

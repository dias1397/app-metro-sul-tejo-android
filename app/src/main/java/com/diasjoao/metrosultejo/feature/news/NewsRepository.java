package com.diasjoao.metrosultejo.feature.news;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class NewsRepository {

    private static final String NEWS_URL = "https://www.mts.pt/category/noticias/";
    private static final int MAX_NEWS = 15;

    private NewsRepository() {
    }

    public static List<News> fetchNews() throws IOException {
        Document document = Jsoup.connect(NEWS_URL).get();
        Element main = document.getElementById("main");
        Element newsList = main == null
                ? null
                : main.select("div > section > ul").first();
        if (newsList == null) {
            throw new IOException("News list was not found on the MTS page");
        }

        Elements items = newsList.children();
        List<News> newsItems = new ArrayList<>();
        for (Element item : items.subList(0, Math.min(items.size(), MAX_NEWS))) {
            Element image = item.selectFirst("figure.pages-news__figure");
            if (image == null) {
                throw new IOException("News item does not contain an image element");
            }

            News news = new News();
            news.setTitle(item.select("a > h4.pages-news__title").text());
            news.setUrl(item.select("a").attr("href"));
            news.setDetails(item.select("p").text());
            news.setDate(item.select("h6.pages-news__date").text());
            news.setImageUrl(image.attr("style")
                    .replaceAll(".*url\\(['\"]?(.*?)['\"]?\\).*", "$1"));
            newsItems.add(news);
        }
        return newsItems;
    }
}

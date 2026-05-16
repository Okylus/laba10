package lb10;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HtmlNewsParser {

    private static final String DEFAULT_SOURCE = "https://lenta.ru/";
    private static final Pattern NEWS_PATTERN = Pattern.compile(
            "(?is)<(?:h1|h2|h3|a)\\b[^>]*>(.*?)</(?:h1|h2|h3|a)>"
    );
    private static final Pattern TAG_PATTERN = Pattern.compile("(?is)<[^>]+>");

    public static void main(String[] args) {
        String source = args.length > 0 ? args[0] : DEFAULT_SOURCE;

        try {
            String html = loadHtml(source);
            Set<String> news = parseNewsTitles(html);

            if (news.isEmpty()) {
                System.out.println("Новости не найдены. Попробуйте передать другой сайт или HTML-файл.");
                return;
            }

            System.out.println("Найденные новости:");
            int index = 1;
            for (String title : news) {
                System.out.println(index + ". " + title);
                index++;
            }
        } catch (Exception e) {
            System.out.println("Ошибка при разборе HTML: " + e.getMessage());
        }
    }

    private static String loadHtml(String source) throws IOException, InterruptedException {
        if (!source.startsWith("http://") && !source.startsWith("https://")) {
            Path localPath = Path.of(source);
            if (Files.exists(localPath)) {
                return Files.readString(localPath, StandardCharsets.UTF_8);
            }
            throw new IOException("HTML-файл не найден: " + localPath.toAbsolutePath());
        }

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(source))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Mozilla/5.0")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() >= 400) {
            throw new IOException("сервер вернул код " + response.statusCode());
        }

        return response.body();
    }

    private static Set<String> parseNewsTitles(String html) {
        Set<String> titles = new LinkedHashSet<>();
        Matcher matcher = NEWS_PATTERN.matcher(html);

        while (matcher.find()) {
            String title = cleanText(matcher.group(1));
            if (isGoodTitle(title)) {
                titles.add(title);
            }
        }

        return titles;
    }

    private static String cleanText(String htmlText) {
        String withoutTags = TAG_PATTERN.matcher(htmlText).replaceAll(" ");
        return withoutTags
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static boolean isGoodTitle(String title) {
        return title.length() >= 12
                && title.length() <= 180
                && !title.equalsIgnoreCase("новости")
                && !title.equalsIgnoreCase("главное");
    }
}

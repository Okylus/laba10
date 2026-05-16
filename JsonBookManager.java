package lb10;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class JsonBookManager {

    private static final String FILE_PATH = "example.json";
    private static final Pattern BOOK_PATTERN = Pattern.compile(
            "\\{\\s*\"title\"\\s*:\\s*\"(.*?)\"\\s*,\\s*\"author\"\\s*:\\s*\"(.*?)\"\\s*,\\s*\"year\"\\s*:\\s*(\\d+)\\s*}",
            Pattern.DOTALL
    );

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n--- Меню управления библиотекой (JSON) ---");
            System.out.println("1. Добавить новую книгу");
            System.out.println("2. Найти книгу по автору или году");
            System.out.println("3. Удалить книгу по названию");
            System.out.println("0. Выход");
            System.out.print("Выберите действие: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    System.out.print("Введите название книги: ");
                    String title = scanner.nextLine();
                    System.out.print("Введите автора: ");
                    String author = scanner.nextLine();
                    System.out.print("Введите год издания: ");
                    try {
                        int year = Integer.parseInt(scanner.nextLine());
                        addBook(title, author, year);
                    } catch (NumberFormatException e) {
                        System.out.println("Ошибка: год должен быть числом.");
                    }
                    break;
                case "2":
                    System.out.print("Введите автора или год для поиска: ");
                    String query = scanner.nextLine();
                    searchBooks(query);
                    break;
                case "3":
                    System.out.print("Введите название книги для удаления: ");
                    String titleToDelete = scanner.nextLine();
                    deleteBook(titleToDelete);
                    break;
                case "0":
                    running = false;
                    System.out.println("Выход из программы.");
                    break;
                default:
                    System.out.println("Неверный ввод. Попробуйте снова.");
            }
        }
    }

    private static void addBook(String title, String author, int year) {
        try {
            List<Book> books = readBooks();
            books.add(new Book(title, author, year));
            saveBooks(books);
            System.out.println("Книга успешно добавлена!");
        } catch (Exception e) {
            System.out.println("Ошибка при добавлении книги: " + e.getMessage());
        }
    }

    private static void searchBooks(String query) {
        try {
            List<Book> foundBooks = readBooks().stream()
                    .filter(book -> book.author.equalsIgnoreCase(query) || String.valueOf(book.year).equals(query))
                    .collect(Collectors.toList());

            if (foundBooks.isEmpty()) {
                System.out.println("Книги по вашему запросу не найдены.");
                return;
            }

            System.out.println("\nРезультаты поиска:");
            foundBooks.forEach(book -> {
                System.out.println("- Название книги: " + book.title);
                System.out.println("  Автор: " + book.author);
                System.out.println("  Год издания: " + book.year);
            });
        } catch (Exception e) {
            System.out.println("Ошибка при поиске книг: " + e.getMessage());
        }
    }

    private static void deleteBook(String titleToDelete) {
        try {
            List<Book> books = readBooks();
            boolean isDeleted = false;
            Iterator<Book> iterator = books.iterator();

            while (iterator.hasNext()) {
                Book book = iterator.next();
                if (book.title.equalsIgnoreCase(titleToDelete)) {
                    iterator.remove();
                    isDeleted = true;
                }
            }

            if (isDeleted) {
                saveBooks(books);
                System.out.println("Книга \"" + titleToDelete + "\" успешно удалена.");
            } else {
                System.out.println("Книга с названием \"" + titleToDelete + "\" не найдена.");
            }
        } catch (Exception e) {
            System.out.println("Ошибка при удалении книги: " + e.getMessage());
        }
    }

    private static List<Book> readBooks() throws IOException {
        File file = getJsonFile();
        if (!file.exists()) {
            saveBooks(new ArrayList<>());
        }

        String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        List<Book> books = new ArrayList<>();
        Matcher matcher = BOOK_PATTERN.matcher(json);

        while (matcher.find()) {
            String title = unescape(matcher.group(1));
            String author = unescape(matcher.group(2));
            int year = Integer.parseInt(matcher.group(3));
            books.add(new Book(title, author, year));
        }

        return books;
    }

    private static void saveBooks(List<Book> books) throws IOException {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"books\": [\n");

        for (int i = 0; i < books.size(); i++) {
            Book book = books.get(i);
            json.append("    {\n");
            json.append("      \"title\": \"").append(escape(book.title)).append("\",\n");
            json.append("      \"author\": \"").append(escape(book.author)).append("\",\n");
            json.append("      \"year\": ").append(book.year).append("\n");
            json.append("    }");

            if (i < books.size() - 1) {
                json.append(",");
            }
            json.append("\n");
        }

        json.append("  ]\n");
        json.append("}\n");

        Files.writeString(getJsonFile().toPath(), json.toString(), StandardCharsets.UTF_8);
    }

    private static File getJsonFile() {
        File[] possibleFiles = {
                new File(FILE_PATH),
                new File("lb10", FILE_PATH),
                new File(getClassDirectory(), FILE_PATH),
                new File(getClassDirectory().getParentFile(), FILE_PATH)
        };

        for (File file : possibleFiles) {
            if (file != null && file.exists()) {
                return file;
            }
        }

        return new File(FILE_PATH);
    }

    private static File getClassDirectory() {
        try {
            return new File(JsonBookManager.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI());
        } catch (Exception e) {
            return new File(".");
        }
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String unescape(String value) {
        return value.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static class Book {
        private final String title;
        private final String author;
        private final int year;

        private Book(String title, String author, int year) {
            this.title = title;
            this.author = author;
            this.year = year;
        }
    }
}

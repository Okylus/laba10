package lb10;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class XmlBookManager {

    private static final String FILE_PATH = "xml.ex.xml";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n--- Меню управления библиотекой ---");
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
                    String year = scanner.nextLine();
                    addBook(title, author, year);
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

    private static void addBook(String title, String author, String year) {
        try {
            Document doc = getDocument();
            Element rootElement = doc.getDocumentElement();

            Element newBook = doc.createElement("book");

            Element titleElement = doc.createElement("title");
            titleElement.appendChild(doc.createTextNode(title));
            newBook.appendChild(titleElement);

            Element authorElement = doc.createElement("author");
            authorElement.appendChild(doc.createTextNode(author));
            newBook.appendChild(authorElement);

            Element yearElement = doc.createElement("year");
            yearElement.appendChild(doc.createTextNode(year));
            newBook.appendChild(yearElement);

            rootElement.appendChild(newBook);
            saveDocument(doc);

            System.out.println("Книга успешно добавлена!");
        } catch (Exception e) {
            System.out.println("Ошибка при добавлении книги: " + e.getMessage());
        }
    }

    private static void searchBooks(String query) {
        try {
            Document doc = getDocument();
            NodeList nodeList = doc.getElementsByTagName("book");

            List<Element> foundBooks = IntStream.range(0, nodeList.getLength())
                    .mapToObj(nodeList::item)
                    .filter(node -> node.getNodeType() == Node.ELEMENT_NODE)
                    .map(node -> (Element) node)
                    .filter(element -> {
                        String author = getText(element, "author");
                        String year = getText(element, "year");
                        return author.equalsIgnoreCase(query) || year.equals(query);
                    })
                    .collect(Collectors.toList());

            if (foundBooks.isEmpty()) {
                System.out.println("Книги по вашему запросу не найдены.");
                return;
            }

            System.out.println("Найденные книги:");
            for (Element book : foundBooks) {
                String title = getText(book, "title");
                String author = getText(book, "author");
                String year = getText(book, "year");
                System.out.printf("- \"%s\", автор: %s, год: %s%n", title, author, year);
            }
        } catch (Exception e) {
            System.out.println("Ошибка при поиске книг: " + e.getMessage());
        }
    }

    private static void deleteBook(String titleToDelete) {
        try {
            Document doc = getDocument();
            NodeList nodeList = doc.getElementsByTagName("book");
            boolean isDeleted = false;

            for (int i = 0; i < nodeList.getLength(); i++) {
                Node node = nodeList.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }

                Element element = (Element) node;
                String title = getText(element, "title");

                if (title.equalsIgnoreCase(titleToDelete)) {
                    element.getParentNode().removeChild(element);
                    isDeleted = true;
                    break;
                }
            }

            if (isDeleted) {
                doc.normalize();
                saveDocument(doc);
                System.out.println("Книга \"" + titleToDelete + "\" успешно удалена.");
            } else {
                System.out.println("Книга с таким названием не найдена.");
            }
        } catch (Exception e) {
            System.out.println("Ошибка при удалении книги: " + e.getMessage());
        }
    }

    private static Document getDocument() throws Exception {
        File xmlFile = getXmlFile();
        if (!xmlFile.exists()) {
            throw new IllegalStateException("Файл не найден: " + xmlFile.getAbsolutePath());
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(xmlFile);
    }

    private static void saveDocument(Document doc) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");

        DOMSource source = new DOMSource(doc);
        StreamResult result = new StreamResult(getXmlFile());
        transformer.transform(source, result);
    }

    private static String getText(Element element, String tagName) {
        Node node = element.getElementsByTagName(tagName).item(0);
        return node == null ? "" : node.getTextContent();
    }

    private static File getXmlFile() {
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
            return new File(XmlBookManager.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI());
        } catch (Exception e) {
            return new File(".");
        }
    }
}

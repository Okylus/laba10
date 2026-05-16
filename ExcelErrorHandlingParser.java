package lb10;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class ExcelErrorHandlingParser {

    private static final String DEFAULT_FILE_PATH = "example.xlsx";

    public static void main(String[] args) {
        String filePath = args.length > 0 ? args[0] : DEFAULT_FILE_PATH;

        try {
            File file = new File(filePath);
            if (!file.exists()) {
                System.out.println("Файл Excel не найден: " + file.getAbsolutePath());
                System.out.println("Передайте путь к файлу так: java -cp . lb10.ExcelErrorHandlingParser data.xlsx");
                return;
            }

            List<List<String>> rows = readFirstSheet(file);
            if (rows.isEmpty()) {
                System.out.println("В первом листе нет данных.");
                return;
            }

            System.out.println("Данные из первого листа:");
            for (int i = 0; i < rows.size(); i++) {
                System.out.println("Строка " + (i + 1) + ": " + String.join(" | ", rows.get(i)));
            }
        } catch (Exception e) {
            System.out.println("Ошибка при чтении Excel-файла: " + e.getMessage());
        }
    }

    private static List<List<String>> readFirstSheet(File file) throws Exception {
        try (ZipFile zipFile = new ZipFile(file)) {
            List<String> sharedStrings = readSharedStrings(zipFile);
            ZipEntry sheetEntry = zipFile.getEntry("xl/worksheets/sheet1.xml");

            if (sheetEntry == null) {
                throw new IllegalArgumentException("не найден первый лист xl/worksheets/sheet1.xml");
            }

            try (InputStream inputStream = zipFile.getInputStream(sheetEntry)) {
                Document document = createDocument(inputStream);
                NodeList rowNodes = document.getElementsByTagName("row");
                List<List<String>> rows = new ArrayList<>();

                for (int i = 0; i < rowNodes.getLength(); i++) {
                    Node rowNode = rowNodes.item(i);
                    NodeList cellNodes = rowNode.getChildNodes();
                    List<String> row = new ArrayList<>();

                    for (int j = 0; j < cellNodes.getLength(); j++) {
                        Node cellNode = cellNodes.item(j);
                        if ("c".equals(cellNode.getNodeName())) {
                            row.add(readCell(cellNode, sharedStrings));
                        }
                    }

                    rows.add(row);
                }

                return rows;
            }
        }
    }

    private static List<String> readSharedStrings(ZipFile zipFile) throws Exception {
        List<String> sharedStrings = new ArrayList<>();
        ZipEntry entry = zipFile.getEntry("xl/sharedStrings.xml");
        if (entry == null) {
            return sharedStrings;
        }

        try (InputStream inputStream = zipFile.getInputStream(entry)) {
            Document document = createDocument(inputStream);
            NodeList items = document.getElementsByTagName("si");

            for (int i = 0; i < items.getLength(); i++) {
                sharedStrings.add(items.item(i).getTextContent());
            }
        }

        return sharedStrings;
    }

    private static String readCell(Node cellNode, List<String> sharedStrings) {
        Node typeNode = cellNode.getAttributes().getNamedItem("t");
        String type = typeNode == null ? "" : typeNode.getNodeValue();
        String value = getChildText(cellNode, "v");

        if (value.isEmpty()) {
            value = getChildText(cellNode, "is");
        }

        if ("s".equals(type)) {
            try {
                int index = Integer.parseInt(value);
                return index >= 0 && index < sharedStrings.size() ? sharedStrings.get(index) : "";
            } catch (NumberFormatException e) {
                return "";
            }
        }

        return value;
    }

    private static String getChildText(Node node, String childName) {
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (childName.equals(child.getNodeName())) {
                return child.getTextContent();
            }
        }
        return "";
    }

    private static Document createDocument(InputStream inputStream) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(inputStream);
    }
}

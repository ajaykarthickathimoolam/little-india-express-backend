package com.littleindiaexpress.bulkimport.application;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CsvCatalogueParser {

    public static final List<String> REQUIRED_HEADERS = List.of(
            "category",
            "product_name",
            "sku",
            "pack_label",
            "price_usd",
            "stock_on_hand",
            "safety_stock",
            "publish"
    );

    public List<ImportRow> parse(InputStream input) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new BusinessException("IMPORT_INVALID", "CSV is empty");
            }
            if (headerLine.startsWith("\uFEFF")) {
                headerLine = headerLine.substring(1);
            }
            List<String> headers = parseLine(headerLine).stream()
                    .map(value -> value.trim().toLowerCase(Locale.ROOT))
                    .toList();
            Map<String, Integer> index = new HashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                index.put(headers.get(i), i);
            }
            for (String required : REQUIRED_HEADERS) {
                if (!index.containsKey(required)) {
                    throw new BusinessException("IMPORT_INVALID", "Missing column: " + required);
                }
            }

            List<ImportRow> rows = new ArrayList<>();
            String line;
            int rowNumber = 1;
            while ((line = reader.readLine()) != null) {
                rowNumber++;
                if (line.isBlank()) {
                    continue;
                }
                List<String> cells = parseLine(line);
                rows.add(new ImportRow(
                        rowNumber,
                        cell(cells, index, "category"),
                        cell(cells, index, "product_name"),
                        cell(cells, index, "description"),
                        cell(cells, index, "image_url"),
                        cell(cells, index, "sku"),
                        cell(cells, index, "pack_label"),
                        cell(cells, index, "price_usd"),
                        cell(cells, index, "stock_on_hand"),
                        cell(cells, index, "safety_stock"),
                        cell(cells, index, "publish")
                ));
            }
            return rows;
        } catch (IOException exception) {
            throw new BusinessException("IMPORT_INVALID", "CSV could not be read");
        }
    }

    private static String cell(List<String> cells, Map<String, Integer> index, String name) {
        Integer at = index.get(name);
        if (at == null || at >= cells.size()) {
            return "";
        }
        return cells.get(at).trim();
    }

    static List<String> parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else if (ch == '"') {
                inQuotes = true;
            } else if (ch == ',') {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        cells.add(current.toString());
        return cells;
    }

    public record ImportRow(
            int rowNumber,
            String category,
            String productName,
            String description,
            String imageUrl,
            String sku,
            String packLabel,
            String priceUsd,
            String stockOnHand,
            String safetyStock,
            String publish
    ) {
    }
}

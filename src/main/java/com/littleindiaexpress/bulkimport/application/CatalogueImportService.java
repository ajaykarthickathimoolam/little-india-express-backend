package com.littleindiaexpress.bulkimport.application;

import com.littleindiaexpress.bulkimport.application.CsvCatalogueParser.ImportRow;
import com.littleindiaexpress.bulkimport.application.dto.ImportResult;
import com.littleindiaexpress.bulkimport.application.dto.ImportRowResult;
import com.littleindiaexpress.catalogue.application.port.in.CatalogueWriteUseCase;
import com.littleindiaexpress.catalogue.application.port.in.CatalogueWriteUseCase.CategoryRef;
import com.littleindiaexpress.catalogue.application.port.in.CatalogueWriteUseCase.ProductRef;
import com.littleindiaexpress.catalogue.application.port.in.CatalogueWriteUseCase.VariantRef;
import com.littleindiaexpress.inventory.application.port.in.EnsureStockUseCase;
import com.littleindiaexpress.pricing.application.port.in.SetPriceUseCase;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class CatalogueImportService {

    private final CsvCatalogueParser parser;
    private final CatalogueWriteUseCase catalogue;
    private final SetPriceUseCase pricing;
    private final EnsureStockUseCase inventory;

    public CatalogueImportService(
            CsvCatalogueParser parser,
            CatalogueWriteUseCase catalogue,
            SetPriceUseCase pricing,
            EnsureStockUseCase inventory
    ) {
        this.parser = parser;
        this.catalogue = catalogue;
        this.pricing = pricing;
        this.inventory = inventory;
    }

    public ImportResult importCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("IMPORT_INVALID", "Upload a CSV file");
        }
        List<ImportRow> rows;
        try {
            rows = parser.parse(file.getInputStream());
        } catch (IOException exception) {
            throw new BusinessException("IMPORT_INVALID", "CSV could not be read");
        }
        if (rows.isEmpty()) {
            throw new BusinessException("IMPORT_INVALID", "CSV has no data rows");
        }

        List<ImportRowResult> results = new ArrayList<>();
        int created = 0;
        int updated = 0;
        int failed = 0;
        for (ImportRow row : rows) {
            try {
                ImportRowResult result = importRow(row);
                results.add(result);
                if ("CREATED".equals(result.status())) {
                    created++;
                } else if ("UPDATED".equals(result.status())) {
                    updated++;
                } else {
                    failed++;
                }
            } catch (RuntimeException exception) {
                failed++;
                results.add(new ImportRowResult(
                        row.rowNumber(),
                        blankToNull(row.sku()),
                        blankToNull(row.productName()),
                        "FAILED",
                        messageOf(exception)
                ));
            }
        }
        return new ImportResult(rows.size(), created, updated, failed, results);
    }

    private ImportRowResult importRow(ImportRow row) {
        require(row.category(), "category is required");
        require(row.productName(), "product_name is required");
        require(row.sku(), "sku is required");
        require(row.packLabel(), "pack_label is required");

        long amountMinor = parsePriceUsd(row.priceUsd());
        int onHand = parsePositiveInt(row.stockOnHand(), "stock_on_hand");
        int safety = parseNonNegativeInt(row.safetyStock(), "safety_stock");
        boolean publish = parsePublish(row.publish());

        CategoryRef category = catalogue.ensureCategory(row.category());
        ProductRef product = catalogue.ensureProduct(
                category.categoryId(),
                row.productName(),
                blankToNull(row.description()),
                blankToNull(row.imageUrl())
        );

        String sku = row.sku().trim().toUpperCase(Locale.ROOT);
        boolean variantCreated = false;
        UUID variantId;
        Optional<ProductRef> bySku = catalogue.findProductBySku(sku);
        if (bySku.isPresent()) {
            ProductRef owner = bySku.get();
            if (!owner.productId().equals(product.productId())) {
                throw new BusinessException(
                        "IMPORT_INVALID",
                        "SKU " + sku + " already belongs to another product"
                );
            }
            variantId = owner.variants().stream()
                    .filter(variant -> variant.sku().equals(sku))
                    .map(VariantRef::variantId)
                    .findFirst()
                    .orElseThrow();
            product = owner;
        } else {
            product = catalogue.addVariant(product.productId(), sku, row.packLabel());
            variantId = product.variants().stream()
                    .filter(variant -> variant.sku().equals(sku))
                    .map(VariantRef::variantId)
                    .findFirst()
                    .orElseThrow();
            variantCreated = true;
        }

        setPriceIfChanged(variantId, amountMinor);
        inventory.ensureStock(variantId, onHand, safety);

        if (publish && !"PUBLISHED".equals(product.status())) {
            product = catalogue.publishProduct(product.productId());
        }

        String status = variantCreated ? "CREATED" : "UPDATED";
        String message = variantCreated
                ? "Imported pack " + sku + " under " + product.name()
                : "Updated pack " + sku + " under " + product.name();
        return new ImportRowResult(row.rowNumber(), sku, product.name(), status, message);
    }

    private void setPriceIfChanged(UUID variantId, long amountMinor) {
        try {
            pricing.setPrice(variantId, amountMinor, null);
        } catch (BusinessException exception) {
            if (!"INVALID_PRICE".equals(exception.code())
                    || exception.getMessage() == null
                    || !exception.getMessage().contains("already has this price")) {
                throw exception;
            }
        }
    }

    private static long parsePriceUsd(String raw) {
        require(raw, "price_usd is required");
        String cleaned = raw.trim().replace("$", "");
        try {
            BigDecimal dollars = new BigDecimal(cleaned);
            if (dollars.signum() <= 0) {
                throw new BusinessException("IMPORT_INVALID", "price_usd must be greater than zero");
            }
            return dollars.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw new BusinessException("IMPORT_INVALID", "price_usd must look like 12.99");
        }
    }

    private static int parsePositiveInt(String raw, String field) {
        int value = parseNonNegativeInt(raw, field);
        if (value <= 0) {
            throw new BusinessException("IMPORT_INVALID", field + " must be greater than zero");
        }
        return value;
    }

    private static int parseNonNegativeInt(String raw, String field) {
        require(raw, field + " is required");
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < 0) {
                throw new BusinessException("IMPORT_INVALID", field + " cannot be negative");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new BusinessException("IMPORT_INVALID", field + " must be a whole number");
        }
    }

    private static boolean parsePublish(String raw) {
        require(raw, "publish is required");
        String value = raw.trim().toLowerCase(Locale.ROOT);
        return value.equals("yes") || value.equals("true") || value.equals("1") || value.equals("y");
    }

    private static void require(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException("IMPORT_INVALID", message);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String messageOf(RuntimeException exception) {
        if (exception instanceof BusinessException business) {
            return business.getMessage();
        }
        return exception.getMessage() == null ? "Import failed" : exception.getMessage();
    }
}

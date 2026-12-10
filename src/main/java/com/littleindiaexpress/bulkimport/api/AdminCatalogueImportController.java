package com.littleindiaexpress.bulkimport.api;

import com.littleindiaexpress.bulkimport.application.CatalogueImportService;
import com.littleindiaexpress.bulkimport.application.dto.ImportResult;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/catalogue")
public class AdminCatalogueImportController {

    private final CatalogueImportService imports;

    public AdminCatalogueImportController(CatalogueImportService imports) {
        this.imports = imports;
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult importCatalogue(@RequestPart("file") MultipartFile file) {
        return imports.importCsv(file);
    }
}

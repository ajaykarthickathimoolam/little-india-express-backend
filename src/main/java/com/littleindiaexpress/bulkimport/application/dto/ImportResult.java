package com.littleindiaexpress.bulkimport.application.dto;

import java.util.List;

public record ImportResult(
        int totalRows,
        int created,
        int updated,
        int failed,
        List<ImportRowResult> rows
) {
}

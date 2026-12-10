package com.littleindiaexpress.reporting.application.port.in;

import com.littleindiaexpress.reporting.application.dto.CodReportRow;
import com.littleindiaexpress.reporting.application.dto.DailySalesResponse;

import java.util.List;

public interface GetReportsUseCase {

    List<DailySalesResponse> salesByDay(int days);

    List<CodReportRow> codOpenItems(int limit);
}

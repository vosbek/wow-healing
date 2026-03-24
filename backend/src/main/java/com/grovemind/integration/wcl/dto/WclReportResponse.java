package com.grovemind.integration.wcl.dto;

import java.util.List;

/**
 * DTO for WCL GraphQL report metadata response.
 */
public record WclReportResponse(
        String title,
        long startTime,
        long endTime,
        List<WclFightResponse> fights
) {
}

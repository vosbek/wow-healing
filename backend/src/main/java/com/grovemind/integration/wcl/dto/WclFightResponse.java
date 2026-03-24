package com.grovemind.integration.wcl.dto;

/**
 * DTO for a single fight within a WCL report.
 */
public record WclFightResponse(
        int id,
        String name,
        int encounterID,
        long startTime,
        long endTime,
        boolean kill,
        int difficulty,
        int size
) {
}

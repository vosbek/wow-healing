package com.grovemind.api.controller;

import com.grovemind.sync.SyncScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@RestController
@RequestMapping("/sync")
public class SyncController {

    private static final Logger log = LoggerFactory.getLogger(SyncController.class);

    private final SyncScheduler syncScheduler;
    private final AtomicReference<SyncStatus> lastSyncStatus = new AtomicReference<>(
            new SyncStatus("NEVER", null, null));

    public SyncController(SyncScheduler syncScheduler) {
        this.syncScheduler = syncScheduler;
    }

    @PostMapping("/trigger")
    public ResponseEntity<Map<String, String>> triggerSync() {
        lastSyncStatus.set(new SyncStatus("RUNNING", LocalDateTime.now(), null));

        try {
            syncScheduler.syncAll();
            lastSyncStatus.set(new SyncStatus("SUCCESS", LocalDateTime.now(), null));
            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "timestamp", LocalDateTime.now().toString()));
        } catch (Exception e) {
            log.error("Manual sync trigger failed", e);
            lastSyncStatus.set(new SyncStatus("FAILED", LocalDateTime.now(), e.getMessage()));
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "FAILED",
                    "error", e.getMessage() != null ? e.getMessage() : "Unknown error"));
        }
    }

    @GetMapping("/status")
    public Map<String, Object> getSyncStatus() {
        SyncStatus status = lastSyncStatus.get();
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("status", status.status());
        result.put("lastSyncTime", status.lastSyncTime() != null ? status.lastSyncTime().toString() : null);
        result.put("errorMessage", status.errorMessage());
        return result;
    }

    private record SyncStatus(String status, LocalDateTime lastSyncTime, String errorMessage) {}
}

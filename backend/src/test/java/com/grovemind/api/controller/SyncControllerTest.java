package com.grovemind.api.controller;

import com.grovemind.sync.SyncScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SyncController.class)
class SyncControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SyncScheduler syncScheduler;

    @Test
    void triggerSync_success() throws Exception {
        doNothing().when(syncScheduler).syncAll();

        mockMvc.perform(post("/sync/trigger"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void triggerSync_failure() throws Exception {
        doThrow(new RuntimeException("Sync failed")).when(syncScheduler).syncAll();

        mockMvc.perform(post("/sync/trigger"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void getSyncStatus_returnsStatus() throws Exception {
        mockMvc.perform(get("/sync/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").exists());
    }

    @Test
    void getSyncStatus_afterSuccess_showsSuccess() throws Exception {
        doNothing().when(syncScheduler).syncAll();
        mockMvc.perform(post("/sync/trigger"));

        mockMvc.perform(get("/sync/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.lastSyncTime").exists());
    }
}

package com.autoheal.tests;

import com.autoheal.AutoHealApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.springframework.test.web.servlet.MockMvc;
import org.testng.annotations.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AutoHealApplication.class)
@AutoConfigureMockMvc
public class ApiIntegrationTests extends AbstractTestNGSpringContextTests {

    @Autowired
    private MockMvc mockMvc;

    @Test(groups = {"unit", "api"})
    public void dashboardAndSuitesEndpointsReturnRealData() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRuns").isNumber())
                .andExpect(jsonPath("$.trendSeries").isArray());

        mockMvc.perform(get("/api/tests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("all"));
    }

    @Test(groups = {"unit", "api"})
    public void healingReportsAndSettingsEndpointsWork() throws Exception {
        mockMvc.perform(get("/api/healing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/healing/nonexistent-id"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autoHealThreshold").isNumber());

        String payload = """
                {
                  "healingEnabled": true,
                  "autoHealThreshold": 85,
                  "manualApprovalThreshold": 70,
                  "ambiguityMargin": 5,
                  "maxRetries": 5,
                  "manualApprovalEnabled": true,
                  "browser": "chrome",
                  "headless": true
                }
                """;
        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxRetries").value(1));
    }

    @Test(groups = {"unit", "api"})
    public void eventsRecentEndpointWorks() throws Exception {
        mockMvc.perform(get("/api/events/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}

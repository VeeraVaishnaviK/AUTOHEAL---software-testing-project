package com.autoheal.controller;

import com.autoheal.model.TestRunSummary;
import com.autoheal.service.HistoryService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final HistoryService historyService;

    public ReportController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public List<TestRunSummary> listReports() {
        return historyService.getAllTestRuns();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TestRunSummary> getReport(@PathVariable String id) {
        return historyService.getTestRun(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/{id}/html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getHtmlReport(@PathVariable String id) throws IOException {
        Path htmlFile = historyService.getDataDir().resolve("reports").resolve(id + ".html");
        if (!Files.exists(htmlFile)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Files.readString(htmlFile, StandardCharsets.UTF_8));
    }
}

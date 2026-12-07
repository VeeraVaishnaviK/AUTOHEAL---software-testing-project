package com.autoheal.controller;

import com.autoheal.model.RunRequest;
import com.autoheal.model.RunStatusResponse;
import com.autoheal.service.TestExecutionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tests")
public class TestExecutionController {

    private final TestExecutionService executionService;

    public TestExecutionController(TestExecutionService executionService) {
        this.executionService = executionService;
    }

    @GetMapping
    public List<Map<String, Object>> listSuites() {
        return executionService.listSuites();
    }

    @PostMapping("/run")
    public RunStatusResponse startRun(@RequestBody(required = false) RunRequest request) {
        return executionService.startRun(request);
    }

    @GetMapping("/status/{id}")
    public ResponseEntity<RunStatusResponse> getStatus(@PathVariable String id) {
        return executionService.getStatus(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/stop/{id}")
    public ResponseEntity<Map<String, Object>> stopRun(@PathVariable String id) {
        boolean stopped = executionService.stopRun(id);
        if (!stopped) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("runId", id, "stopRequested", true));
    }
}

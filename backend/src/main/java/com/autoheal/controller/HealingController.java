package com.autoheal.controller;

import com.autoheal.model.HealingRecord;
import com.autoheal.service.HistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/healing")
public class HealingController {

    private final HistoryService historyService;

    public HealingController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public List<HealingRecord> getAll() {
        return historyService.getAllHealingRecords();
    }

    @GetMapping("/{id}")
    public ResponseEntity<HealingRecord> getById(@PathVariable String id) {
        return historyService.getHealingRecord(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<HealingRecord> approve(@PathVariable String id) {
        return historyService.updateApprovalStatus(id, "APPROVED")
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<HealingRecord> reject(@PathVariable String id) {
        return historyService.updateApprovalStatus(id, "REJECTED")
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}

package com.autoheal.service;

import com.autoheal.config.AutoHealProperties;
import com.autoheal.model.HealingRecord;
import com.autoheal.model.TestRunSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Thread-safe, atomic JSON persistence for healing records and test history under data/.
 */
@Service
public class HistoryService {

    private static final Logger log = LoggerFactory.getLogger(HistoryService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final Path dataDir;
    private final Path healingDir;
    private final Path testHistoryDir;

    public HistoryService() {
        this(AutoHealProperties.resolveDirectory("", "data"));
    }

    public HistoryService(Path dataDir) {
        this.dataDir = dataDir;
        this.healingDir = dataDir.resolve("healing-history");
        this.testHistoryDir = dataDir.resolve("test-history");
    }

    public synchronized void saveHealingRecord(HealingRecord record) {
        writeJsonAtomically(healingDir.resolve(record.id() + ".json"), record);
    }

    public synchronized List<HealingRecord> getAllHealingRecords() {
        if (!Files.exists(healingDir)) {
            return List.of();
        }
        List<HealingRecord> records = new ArrayList<>();
        try (Stream<Path> files = Files.list(healingDir)) {
            files.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                try {
                    records.add(MAPPER.readValue(p.toFile(), HealingRecord.class));
                } catch (IOException e) {
                    log.warn("Failed to read healing record {}: {}", p, e.getMessage());
                }
            });
        } catch (IOException e) {
            log.warn("Failed to list healing records: {}", e.getMessage());
        }
        records.sort(Comparator.comparing(HealingRecord::timestamp).reversed());
        return records;
    }

    public synchronized Optional<HealingRecord> getHealingRecord(String id) {
        Path file = healingDir.resolve(id + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(MAPPER.readValue(file.toFile(), HealingRecord.class));
        } catch (IOException e) {
            log.warn("Failed to read healing record {}: {}", id, e.getMessage());
            return Optional.empty();
        }
    }

    public synchronized Optional<HealingRecord> updateApprovalStatus(String id, String approvalStatus) {
        Optional<HealingRecord> existing = getHealingRecord(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        HealingRecord r = existing.get();
        HealingRecord updated = new HealingRecord(
                r.id(), r.timestamp(), r.runId(), r.testName(), r.step(),
                r.originalStrategy(), r.originalLocator(), r.replacementStrategy(), r.replacementLocator(),
                r.score(), r.breakdown(), r.candidates(), r.gateResults(), r.decision(),
                r.retryOutcome(), approvalStatus, r.screenshotPath(), r.domSnapshotPath(), r.reason()
        );
        saveHealingRecord(updated);
        return Optional.of(updated);
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getTestHistoryDir() {
        return testHistoryDir;
    }

    public synchronized void saveTestRun(TestRunSummary summary) {
        writeJsonAtomically(testHistoryDir.resolve(summary.runId() + ".json"), summary);
    }

    public synchronized List<TestRunSummary> getAllTestRuns() {
        if (!Files.exists(testHistoryDir)) {
            return List.of();
        }
        List<TestRunSummary> runs = new ArrayList<>();
        try (Stream<Path> files = Files.list(testHistoryDir)) {
            files.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                try {
                    runs.add(MAPPER.readValue(p.toFile(), TestRunSummary.class));
                } catch (IOException e) {
                    log.warn("Failed to read test run {}: {}", p, e.getMessage());
                }
            });
        } catch (IOException e) {
            log.warn("Failed to list test runs: {}", e.getMessage());
        }
        runs.sort(Comparator.comparing(TestRunSummary::startedAt).reversed());
        return runs;
    }

    public synchronized Optional<TestRunSummary> getTestRun(String runId) {
        Path file = testHistoryDir.resolve(runId + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(MAPPER.readValue(file.toFile(), TestRunSummary.class));
        } catch (IOException e) {
            log.warn("Failed to read test run {}: {}", runId, e.getMessage());
            return Optional.empty();
        }
    }

    public static void writeJsonAtomically(Path target, Object value) {
        try {
            Files.createDirectories(target.getParent());
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            MAPPER.writeValue(tmp.toFile(), value);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicEx) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("Failed to write JSON to {}: {}", target, e.getMessage());
        }
    }
}

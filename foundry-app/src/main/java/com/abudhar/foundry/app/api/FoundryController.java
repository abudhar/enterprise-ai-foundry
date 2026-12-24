package com.abudhar.foundry.app.api;

import com.abudhar.foundry.app.persistence.FoundryOutboxEntity;
import com.abudhar.foundry.app.persistence.FoundryOutboxRepository;
import com.abudhar.foundry.app.persistence.FoundryRunEntity;
import com.abudhar.foundry.app.persistence.FoundryRunRepository;
import com.abudhar.foundry.core.BlueprintPresets;
import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.FoundryBundle;
import com.abudhar.foundry.core.FoundryModels.PresetBlueprint;
import com.abudhar.foundry.core.FoundryModels.TargetSystem;
import com.abudhar.foundry.core.FoundryOrchestrator;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/v1/foundry")
@Tag(name = "Foundry Studio", description = "Run Spec-Driven AI Council, generate BPMN 2.0 / Unifier / SAP BTP artifacts, and download ZIP packs")
public class FoundryController {

    private final FoundryOrchestrator orchestrator;
    private final FoundryRunRepository runRepo;
    private final FoundryOutboxRepository outboxRepo;
    private final ObjectMapper mapper;

    public FoundryController(
            FoundryOrchestrator orchestrator,
            FoundryRunRepository runRepo,
            FoundryOutboxRepository outboxRepo,
            ObjectMapper mapper
    ) {
        this.orchestrator = orchestrator;
        this.runRepo = runRepo;
        this.outboxRepo = outboxRepo;
        this.mapper = mapper;
    }

    @GetMapping("/presets")
    @Operation(summary = "List built-in enterprise blueprint presets")
    public List<PresetBlueprint> presets() {
        return BlueprintPresets.all();
    }

    @PostMapping("/generate")
    @Transactional
    @Operation(summary = "Execute Guardrails -> SDD -> AI Council -> BPMN -> Unifier & SAP BTP generation")
    public FoundryBundle generate(@RequestBody BlueprintRequest request) {
        BlueprintRequest normalized = normalize(request);
        FoundryBundle bundle = orchestrator.generateBundle(normalized);

        if (runRepo.findByRequestHash(bundle.requestHash()).isEmpty()) {
            String csv = normalized.targets().stream().map(Enum::name).collect(Collectors.joining(","));
            FoundryRunEntity saved = runRepo.save(new FoundryRunEntity(
                    bundle.requestHash(),
                    normalized.title(),
                    normalized.domain(),
                    bundle.council().decision(),
                    bundle.council().averageRiskScore(),
                    bundle.guardrails().blocked(),
                    csv
            ));
            outboxRepo.save(new FoundryOutboxEntity(
                    saved.getId(),
                    bundle.guardrails().blocked() ? "BlueprintBlocked" : "BlueprintGenerated",
                    "{\"title\":\"" + normalized.title().replace("\"", "'") + "\",\"decision\":\"" + bundle.council().decision() + "\"}"
            ));
        }
        return bundle;
    }

    @GetMapping("/runs")
    @Operation(summary = "List recent persisted blueprint runs")
    public List<FoundryRunEntity> listRuns() {
        return runRepo.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream().limit(20).toList();
    }

    @PostMapping("/bundle")
    @Operation(summary = "Download full enterprise blueprint artifact pack (.zip)")
    public ResponseEntity<byte[]> downloadBundle(@RequestBody BlueprintRequest request) throws IOException {
        FoundryBundle b = orchestrator.generateBundle(normalize(request));
        Map<String, String> files = new LinkedHashMap<>();
        files.put("specs/SDD_PACK.md", b.sddMarkdown());
        files.put("specs/ADR_001.md", b.council().adrMarkdown());
        files.put("specs/CLAUDE_AGENT_PACK.md", b.claudeAgentPromptPack());
        files.put("workflow/process.bpmn", b.bpmnXml());
        files.put("integrations/oracle-unifier-bp.json", mapper.writerWithDefaultPrettyPrinter().writeValueAsString(b.unifierContract()));
        files.put("integrations/sap-btp-odata.json", mapper.writerWithDefaultPrettyPrinter().writeValueAsString(b.sapBtpContract()));
        files.put("btp/xs-security-module.json", b.sapBtpContract().xsuaaSnippet());
        files.put("btp/mta-module.yaml", b.sapBtpContract().mtaSnippet());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            for (var e : files.entrySet()) {
                zos.putNextEntry(new ZipEntry(e.getKey()));
                zos.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
        }
        String safe = b.request().title().replaceAll("[^a-zA-Z0-9_-]", "_").toLowerCase();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(safe + "-foundry-pack.zip").build().toString())
                .body(baos.toByteArray());
    }

    private BlueprintRequest normalize(BlueprintRequest r) {
        String title = (r.title() == null || r.title().isBlank()) ? "Enterprise Integration Blueprint" : r.title().trim();
        String domain = (r.domain() == null || r.domain().isBlank()) ? "EnterpriseOps" : r.domain().trim();
        String req = (r.requirement() == null) ? "" : r.requirement().trim();
        List<TargetSystem> targets = (r.targets() == null || r.targets().isEmpty())
                ? List.of(TargetSystem.CAMUNDA_BPMN, TargetSystem.ORACLE_UNIFIER, TargetSystem.SAP_BTP, TargetSystem.KAFKA_OUTBOX)
                : r.targets();
        return new BlueprintRequest(title, domain, req, targets, r.requireHumanApproval(), r.requireIdempotency());
    }
}

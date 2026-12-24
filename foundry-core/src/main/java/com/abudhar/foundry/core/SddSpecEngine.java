package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.TargetSystem;
import com.abudhar.foundry.core.FoundryModels.WorkflowStep;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class SddSpecEngine {

    public List<WorkflowStep> deriveSteps(BlueprintRequest req) {
        List<WorkflowStep> steps = new ArrayList<>();
        steps.add(new WorkflowStep("intake_request", "Validate & Deduplicate Request", "SERVICE", "CORE_JAVA"));
        if (req.requireHumanApproval()) {
            steps.add(new WorkflowStep("policy_gate", "Threshold Check Gateway", "GATEWAY", "CAMUNDA"));
            steps.add(new WorkflowStep("manual_approval", "Business / Risk Approval", "USER", "CAMUNDA"));
        }
        if (req.targets().contains(TargetSystem.ORACLE_UNIFIER)) {
            steps.add(new WorkflowStep("sync_unifier_bp", "Create / Update Unifier BP Record", "SERVICE", "ORACLE_UNIFIER"));
        }
        if (req.targets().contains(TargetSystem.SAP_BTP)) {
            steps.add(new WorkflowStep("sync_sap_btp", "Dispatch OData v4 to SAP S/4HANA", "SERVICE", "SAP_BTP"));
        }
        if (req.targets().contains(TargetSystem.KAFKA_OUTBOX)) {
            steps.add(new WorkflowStep("publish_outbox", "Publish Domain Event via Outbox", "SERVICE", "KAFKA_OUTBOX"));
        }
        steps.add(new WorkflowStep("audit_complete", "Persist Immutable Audit Trail", "SERVICE", "CORE_JAVA"));
        return steps;
    }

    public String generateSddMarkdown(BlueprintRequest req, String sanitizedRequirement, List<WorkflowStep> steps) {
        String targets = req.targets().stream().map(Enum::name).collect(Collectors.joining(", "));
        StringBuilder md = new StringBuilder();
        md.append("# Spec-Driven Design Pack (PRD / BRD / DDD / TSD) — ").append(req.title()).append("\n\n");
        md.append("- **Domain:** `").append(req.domain()).append("`\n");
        md.append("- **Target Platforms:** `").append(targets).append("`\n");
        md.append("- **Idempotency Required:** `").append(req.requireIdempotency()).append("`\n");
        md.append("- **Human Approval Gate:** `").append(req.requireHumanApproval()).append("`\n\n");

        md.append("## 1. Problem Statement & Business Requirement (PRD / BRD)\n");
        md.append(sanitizedRequirement).append("\n\n");

        md.append("## 2. Domain-Driven Design (DDD)\n");
        md.append("- **Bounded Context:** `").append(req.domain().toLowerCase().replaceAll("[^a-z0-9]+", "-")).append("`\n");
        md.append("- **Aggregate Root:** `").append(toPascal(req.domain())).append("WorkflowAggregate`\n");
        md.append("- **Core Commands:** `InitiateWorkflowCommand`, `ApproveExceptionCommand`, `SynchronizeTargetCommand`\n");
        md.append("- **Domain Events:** `WorkflowInitiatedEvent`, `TargetSyncedEvent`, `WorkflowFailedToDlqEvent`\n");
        md.append("- **Anti-Corruption Layers:** Dedicated outbound ports isolate domain logic from Unifier WS v1, SAP BTP OData v4, and broker transport.\n\n");

        md.append("## 3. Technical Execution Plan (TSD)\n");
        int idx = 1;
        for (WorkflowStep step : steps) {
            md.append(idx++).append(". **").append(step.name()).append("** (`").append(step.kind())
              .append("` · owner: `").append(step.owner()).append("`)\n");
        }

        md.append("\n## 4. Non-Functional Requirements\n");
        md.append("- Stateless JWT / SAP XSUAA scope authorization on every mutating endpoint.\n");
        md.append("- Retry with exponential backoff + Circuit Breaker fallback + Dead-Letter Queue visibility.\n");
        md.append("- Correlation ID (`X-Correlation-Id`) propagated across REST, BPMN, Outbox, and SAP/Oracle calls.\n");
        return md.toString();
    }

    public String generateClaudeAgentPack(BlueprintRequest req, List<WorkflowStep> steps) {
        return """
                # Multi-Pod Agentic SDD Specification (Claude / MCP Ready)

                Use these structured prompts with `enterprise-ai-foundry` MCP tools:

                1. **Guardrail Gate:** Call `audit_security_and_compliance` before any generation step; halt on `AI-INJ-001`.
                2. **Pod A — Spec Extraction:** Call `generate_enterprise_spec` for *%s* (`%d` derived workflow steps).
                3. **Pod B — Architecture Council:** Call `run_architecture_council` and address every `APPROVE_WITH_CHANGES` or `BLOCK` finding.
                4. **Pod C — Workflow & Enterprise Contracts:** Call `compile_bpmn_workflow`, `create_unifier_bp_mapping`, and `publish_btp_odata_contract`.
                5. **Pod D — Implementation & Verification:** Implement Spring Boot ports, parameterized queries, idempotency checks, and require `mvn -B verify` green.
                """.formatted(req.title(), steps.size());
    }

    private String toPascal(String s) {
        String clean = (s == null || s.isBlank()) ? "Enterprise" : s.replaceAll("[^a-zA-Z0-9]", " ").trim();
        StringBuilder out = new StringBuilder();
        for (String part : clean.split("\\s+")) {
            if (!part.isEmpty()) {
                out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1).toLowerCase());
            }
        }
        return out.isEmpty() ? "Enterprise" : out.toString();
    }
}

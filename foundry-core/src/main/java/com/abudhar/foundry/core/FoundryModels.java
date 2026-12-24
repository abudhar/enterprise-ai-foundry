package com.abudhar.foundry.core;

import java.util.List;
import java.util.Map;

public final class FoundryModels {
    private FoundryModels() {}

    public enum TargetSystem {
        SAP_BTP,
        ORACLE_UNIFIER,
        CAMUNDA_BPMN,
        KAFKA_OUTBOX
    }

    public enum Severity {
        HIGH,
        MEDIUM,
        LOW
    }

    public record BlueprintRequest(
            String title,
            String domain,
            String requirement,
            List<TargetSystem> targets,
            boolean requireHumanApproval,
            boolean requireIdempotency
    ) {}

    public record WorkflowStep(
            String id,
            String name,
            String kind,      // SERVICE | USER | GATEWAY
            String owner      // e.g. CAMUNDA, ORACLE_UNIFIER, SAP_BTP, CORE_JAVA
    ) {}

    public record GuardrailFinding(
            String ruleId,
            Severity severity,
            String category,  // PROMPT_INJECTION | PII_EXPOSURE | RELIABILITY | SECURITY
            String message,
            String recommendation
    ) {}

    public record GuardrailReport(
            boolean blocked,
            int readinessScore,   // 0..100
            String sanitizedPrompt,
            List<GuardrailFinding> findings
    ) {}

    public record CouncilVerdict(
            String persona,
            String focus,
            String stance,        // APPROVE | APPROVE_WITH_CHANGES | BLOCK
            int riskScore,
            String critique,
            String recommendation
    ) {}

    public record CouncilReport(
            String decision,      // APPROVED | APPROVED_WITH_GUARDRAILS | NEEDS_REWORK
            int averageRiskScore,
            List<CouncilVerdict> verdicts,
            String adrMarkdown
    ) {}

    public record UnifierContract(
            String bpName,
            String idempotencyHeader,
            Map<String, Object> samplePayload,
            List<String> validationRules
    ) {}

    public record SapBtpContract(
            String destinationName,
            String odataPath,
            String requiredScope,
            String xsuaaSnippet,
            String mtaSnippet,
            Map<String, Object> sampleODataResponse
    ) {}

    public record FoundryBundle(
            String requestHash,
            BlueprintRequest request,
            GuardrailReport guardrails,
            String sddMarkdown,
            CouncilReport council,
            List<WorkflowStep> steps,
            String bpmnXml,
            UnifierContract unifierContract,
            SapBtpContract sapBtpContract,
            String claudeAgentPromptPack
    ) {}

    public record PresetBlueprint(
            String id,
            String label,
            String summary,
            BlueprintRequest request
    ) {}
}

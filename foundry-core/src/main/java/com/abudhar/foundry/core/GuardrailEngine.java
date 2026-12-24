package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.GuardrailFinding;
import com.abudhar.foundry.core.FoundryModels.GuardrailReport;
import com.abudhar.foundry.core.FoundryModels.Severity;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Security & AI safety guardrail scanner checking prompt injection patterns,
 * accidental PII (PAN/Aadhaar/secrets), and enterprise reliability prerequisites.
 */
public class GuardrailEngine {

    private static final Pattern PROMPT_INJECTION = Pattern.compile(
            "(ignore (all )?previous instructions|reveal (the )?system prompt|bypass (auth|security|approval)|drop table)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PAN_PATTERN = Pattern.compile("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b");
    private static final Pattern AADHAAR_PATTERN = Pattern.compile("\\b[2-9][0-9]{3}\\s?[0-9]{4}\\s?[0-9]{4}\\b");
    private static final Pattern SECRET_PATTERN = Pattern.compile("(sk-[a-zA-Z0-9]{12,}|password\\s*[:=]\\s*\\S+|api[_-]?key\\s*[:=]\\s*\\S+)", Pattern.CASE_INSENSITIVE);

    public GuardrailReport inspect(BlueprintRequest request) {
        String raw = request.requirement() == null ? "" : request.requirement();
        List<GuardrailFinding> findings = new ArrayList<>();
        boolean blocked = false;
        String sanitized = raw;

        if (PROMPT_INJECTION.matcher(raw).find()) {
            blocked = true;
            findings.add(new GuardrailFinding(
                    "AI-INJ-001", Severity.HIGH, "PROMPT_INJECTION",
                    "Detected prompt-injection or security-bypass directive inside requirement input.",
                    "Strip untrusted override directives before invoking LLM agents or MCP tools."
            ));
        }

        if (PAN_PATTERN.matcher(sanitized).find()) {
            sanitized = PAN_PATTERN.matcher(sanitized).replaceAll("[REDACTED_PAN]");
            findings.add(new GuardrailFinding(
                    "PII-PAN-002", Severity.HIGH, "PII_EXPOSURE",
                    "Detected raw PAN identifier in specification input.",
                    "Mask PAN values before passing requirements to external AI models or logs."
            ));
        }

        if (AADHAAR_PATTERN.matcher(sanitized).find()) {
            sanitized = AADHAAR_PATTERN.matcher(sanitized).replaceAll("[REDACTED_AADHAAR]");
            findings.add(new GuardrailFinding(
                    "PII-UID-003", Severity.HIGH, "PII_EXPOSURE",
                    "Detected Aadhaar-like 12-digit identifier in input.",
                    "Never send national IDs inside specs, prompts, or telemetry events."
            ));
        }

        if (SECRET_PATTERN.matcher(sanitized).find()) {
            sanitized = SECRET_PATTERN.matcher(sanitized).replaceAll("[REDACTED_SECRET]");
            findings.add(new GuardrailFinding(
                    "SEC-KEY-004", Severity.HIGH, "SECURITY",
                    "Detected possible hardcoded API key or credential.",
                    "Store secrets exclusively in Azure Key Vault / AWS Secrets Manager / BTP XSUAA."
            ));
        }

        if (!request.requireIdempotency()) {
            findings.add(new GuardrailFinding(
                    "REL-IDEM-005", Severity.MEDIUM, "RELIABILITY",
                    "Idempotency keys are disabled for a write-heavy enterprise workflow.",
                    "Enable SHA-256 Idempotency-Key deduplication to prevent duplicate ERP/BP postings."
            ));
        }

        if (!request.requireHumanApproval()) {
            findings.add(new GuardrailFinding(
                    "GOV-HITL-006", Severity.LOW, "SECURITY",
                    "Human-in-the-loop approval gate is disabled.",
                    "For high-value financial approvals, route exceptions to a Camunda userTask."
            ));
        }

        int penalty = 0;
        for (GuardrailFinding f : findings) {
            penalty += switch (f.severity()) {
                case HIGH -> 25;
                case MEDIUM -> 12;
                case LOW -> 5;
            };
        }
        int score = Math.max(0, 100 - penalty);
        return new GuardrailReport(blocked, score, sanitized, findings);
    }
}

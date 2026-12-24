package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.CouncilReport;
import com.abudhar.foundry.core.FoundryModels.CouncilVerdict;
import com.abudhar.foundry.core.FoundryModels.GuardrailReport;
import com.abudhar.foundry.core.FoundryModels.TargetSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-persona AI Architecture Council producing contextual critiques,
 * risk scoring, and an Architecture Decision Record (ADR).
 */
public class ArchitectureCouncilEngine {

    public CouncilReport evaluate(BlueprintRequest req, GuardrailReport guardrails) {
        List<CouncilVerdict> verdicts = new ArrayList<>();

        boolean hasUnifier = req.targets().contains(TargetSystem.ORACLE_UNIFIER);
        boolean hasBtp = req.targets().contains(TargetSystem.SAP_BTP);
        boolean hasKafka = req.targets().contains(TargetSystem.KAFKA_OUTBOX);

        // 1. Security Paranoid
        int secRisk = guardrails.blocked() ? 95 : (!req.requireHumanApproval() ? 52 : 24);
        String secStance = guardrails.blocked() ? "BLOCK" : (!req.requireHumanApproval() ? "APPROVE_WITH_CHANGES" : "APPROVE");
        verdicts.add(new CouncilVerdict(
                "Security Architect", "Auth, PII & Prompt Safety", secStance, secRisk,
                guardrails.blocked()
                        ? "Blocked: prompt-injection directive detected in requirement input."
                        : "Ensure PAN/Aadhaar masking before logging, enforce XSUAA/JWT scopes per route, and store vendor credentials in vault.",
                req.requireHumanApproval()
                        ? "Keep RBAC separation between initiator and approver roles."
                        : "Add a human approval gate for transactions above policy threshold."
        ));

        // 2. Enterprise Integrator (SAP BTP + Oracle Unifier)
        int intRisk = (hasUnifier && hasBtp) ? 46 : 28;
        verdicts.add(new CouncilVerdict(
                "Enterprise Integration Lead", "SAP BTP, Oracle Unifier & BPMN",
                (hasUnifier && hasBtp) ? "APPROVE_WITH_CHANGES" : "APPROVE", intRisk,
                (hasUnifier && hasBtp)
                        ? "Cross-ERP orchestration (Unifier + SAP S/4HANA) creates partial-failure risk if step 2 fails after step 1 commits."
                        : "Single-target outbound mapping is straightforward with an Anti-Corruption Layer port.",
                "Use Camunda BPMN 2.0 compensation handlers (Saga) plus idempotency keys on every ERP posting."
        ));

        // 3. FinOps & Reliability SRE
        int sreRisk = !req.requireIdempotency() ? 70 : (!hasKafka ? 42 : 22);
        verdicts.add(new CouncilVerdict(
                "Reliability & FinOps SRE", "Latency, Cost & Fault Tolerance",
                (!req.requireIdempotency() || !hasKafka) ? "APPROVE_WITH_CHANGES" : "APPROVE", sreRisk,
                !req.requireIdempotency()
                        ? "Without idempotency, network retries risk duplicate invoices, POs, or disbursements."
                        : (hasKafka ? "Transactional Outbox + Kafka decouples ERP downtime from API latency."
                        : "Synchronous ERP calls can exhaust Tomcat threads during upstream slowdowns."),
                "Bound timeouts, add Resilience4j circuit breakers, and alert on dead-letter queue depth."
        ));

        // 4. Pragmatic Staff Java Engineer
        int staffRisk = 30;
        verdicts.add(new CouncilVerdict(
                "Pragmatic Staff Engineer", "Maintainability & Modularity", "APPROVE", staffRisk,
                "Keep foundry-core framework-free, avoid distributed microservices until throughput justifies it, and gate AI outputs with deterministic validation + CI.",
                "Ship behind a modular monolith first with clean outbound ports and contract tests."
        ));

        int avgRisk = (int) Math.round(verdicts.stream().mapToInt(CouncilVerdict::riskScore).average().orElse(35));
        String decision = guardrails.blocked() ? "NEEDS_REWORK"
                : avgRisk <= 34 ? "APPROVED"
                : "APPROVED_WITH_GUARDRAILS";

        String adr = buildAdr(req, decision, avgRisk, verdicts);
        return new CouncilReport(decision, avgRisk, verdicts, adr);
    }

    private String buildAdr(BlueprintRequest req, String decision, int avgRisk, List<CouncilVerdict> verdicts) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ADR-001: ").append(req.title()).append("\n\n");
        sb.append("- **Decision:** `").append(decision).append("`\n");
        sb.append("- **Consensus Risk Score:** `").append(avgRisk).append("/100`\n");
        sb.append("- **Pattern:** Modular Java 21 core + MCP JSON-RPC 2.0 + BPMN 2.0 Orchestration + Transactional Outbox\n\n");
        sb.append("## Council Review Summary\n\n");
        for (CouncilVerdict v : verdicts) {
            sb.append("- **").append(v.persona()).append("** (`").append(v.stance()).append("`, risk `")
              .append(v.riskScore()).append("`): ").append(v.critique()).append(" *Action:* ").append(v.recommendation()).append("\n");
        }
        return sb.toString();
    }
}

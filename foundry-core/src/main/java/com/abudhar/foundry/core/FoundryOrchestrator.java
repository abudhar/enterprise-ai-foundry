package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.CouncilReport;
import com.abudhar.foundry.core.FoundryModels.FoundryBundle;
import com.abudhar.foundry.core.FoundryModels.GuardrailReport;
import com.abudhar.foundry.core.FoundryModels.SapBtpContract;
import com.abudhar.foundry.core.FoundryModels.UnifierContract;
import com.abudhar.foundry.core.FoundryModels.WorkflowStep;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/**
 * Pure domain orchestrator wiring Guardrails -> SDD Specs -> AI Architecture Council
 * -> Camunda BPMN 2.0 XML -> Oracle Unifier & SAP BTP contracts.
 * Zero Spring dependencies so it runs identically inside MCP stdio, CLI, or Spring Boot.
 */
public class FoundryOrchestrator {

    private final GuardrailEngine guardrailEngine = new GuardrailEngine();
    private final SddSpecEngine sddSpecEngine = new SddSpecEngine();
    private final ArchitectureCouncilEngine councilEngine = new ArchitectureCouncilEngine();
    private final BpmnCompiler bpmnCompiler = new BpmnCompiler();
    private final EnterpriseContractGenerators contractGenerators = new EnterpriseContractGenerators();

    public FoundryBundle generateBundle(BlueprintRequest request) {
        String hash = computeHash(request);
        GuardrailReport guardrails = guardrailEngine.inspect(request);
        List<WorkflowStep> steps = sddSpecEngine.deriveSteps(request);
        String sdd = sddSpecEngine.generateSddMarkdown(request, guardrails.sanitizedPrompt(), steps);
        CouncilReport council = councilEngine.evaluate(request, guardrails);
        String bpmn = bpmnCompiler.compile(request.title(), steps);
        UnifierContract unifier = contractGenerators.generateUnifier(request, hash);
        SapBtpContract btp = contractGenerators.generateSapBtp(request);
        String agentPack = sddSpecEngine.generateClaudeAgentPack(request, steps);

        return new FoundryBundle(hash, request, guardrails, sdd, council, steps, bpmn, unifier, btp, agentPack);
    }

    public GuardrailReport auditOnly(BlueprintRequest request) {
        return guardrailEngine.inspect(request);
    }

    public String computeHash(BlueprintRequest req) {
        String canonical = req.title() + "|" + req.domain() + "|" + req.requirement()
                + "|" + req.targets() + "|" + req.requireHumanApproval() + "|" + req.requireIdempotency();
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}

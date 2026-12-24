package com.abudhar.foundry.mcp;

import com.abudhar.foundry.core.BlueprintPresets;
import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.FoundryBundle;
import com.abudhar.foundry.core.FoundryModels.PresetBlueprint;
import com.abudhar.foundry.core.FoundryModels.TargetSystem;
import com.abudhar.foundry.core.FoundryOrchestrator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure Java Model Context Protocol (MCP) JSON-RPC 2.0 server dispatcher.
 * Supports initialize, ping, tools/list, tools/call, resources/list, resources/read,
 * prompts/list, and prompts/get over both HTTP and stdio transports.
 */
public class FoundryMcpServer {

    private static final String PROTOCOL_VERSION = "2024-11-05";
    private final FoundryOrchestrator orchestrator;
    private final ObjectMapper mapper;

    public FoundryMcpServer(FoundryOrchestrator orchestrator, ObjectMapper mapper) {
        this.orchestrator = orchestrator;
        this.mapper = mapper;
    }

    public Map<String, Object> handle(JsonNode rpcRequest) {
        Object id = rpcRequest.has("id") ? extractId(rpcRequest.get("id")) : null;
        if (!rpcRequest.has("method") || !rpcRequest.get("method").isTextual()) {
            return error(id, -32600, "Invalid Request: missing method");
        }
        String method = rpcRequest.get("method").asText();
        JsonNode params = rpcRequest.has("params") ? rpcRequest.get("params") : mapper.createObjectNode();

        return switch (method) {
            case "initialize" -> ok(id, initializeResult());
            case "notifications/initialized" -> null; // notifications do not return a response
            case "ping" -> ok(id, Map.of());
            case "tools/list" -> ok(id, Map.of("tools", toolDefinitions()));
            case "tools/call" -> handleToolCall(id, params);
            case "resources/list" -> ok(id, Map.of("resources", resourceDefinitions()));
            case "resources/read" -> handleResourceRead(id, params);
            case "prompts/list" -> ok(id, Map.of("prompts", promptDefinitions()));
            case "prompts/get" -> handlePromptGet(id, params);
            default -> error(id, -32601, "Method not found: " + method);
        };
    }

    private Map<String, Object> initializeResult() {
        return Map.of(
                "protocolVersion", PROTOCOL_VERSION,
                "capabilities", Map.of(
                        "tools", Map.of("listChanged", false),
                        "resources", Map.of("subscribe", false, "listChanged", false),
                        "prompts", Map.of("listChanged", false)
                ),
                "serverInfo", Map.of(
                        "name", "enterprise-ai-foundry",
                        "version", "1.0.0"
                )
        );
    }

    private List<Map<String, Object>> toolDefinitions() {
        Map<String, Object> reqSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "title", Map.of("type", "string", "description", "Short title for the integration workflow"),
                        "domain", Map.of("type", "string", "description", "Business domain (e.g., FinanceOperations)"),
                        "requirement", Map.of("type", "string", "description", "Natural-language enterprise requirement"),
                        "targets", Map.of(
                                "type", "array",
                                "items", Map.of("type", "string", "enum", List.of("SAP_BTP", "ORACLE_UNIFIER", "CAMUNDA_BPMN", "KAFKA_OUTBOX"))
                        ),
                        "requireHumanApproval", Map.of("type", "boolean"),
                        "requireIdempotency", Map.of("type", "boolean")
                ),
                "required", List.of("requirement")
        );

        return List.of(
                tool("generate_enterprise_spec", "Generate PRD/BRD/DDD/TSD spec-driven design pack and derived workflow steps", reqSchema),
                tool("run_architecture_council", "Convene 4 opinionated AI architect personas to debate a requirement and produce an ADR", reqSchema),
                tool("compile_bpmn_workflow", "Compile derived workflow steps into valid Camunda-importable BPMN 2.0 XML", reqSchema),
                tool("create_unifier_bp_mapping", "Generate Oracle Primavera Unifier Business Process JSON contract and validation rules", reqSchema),
                tool("publish_btp_odata_contract", "Generate SAP BTP OData v4 contract, XSUAA scope JSON, and MTA descriptor snippet", reqSchema),
                tool("audit_security_and_compliance", "Scan requirement for prompt injection, raw PII (PAN/Aadhaar), secrets, and reliability gaps", reqSchema)
        );
    }

    private Map<String, Object> tool(String name, String description, Map<String, Object> schema) {
        return Map.of("name", name, "description", description, "inputSchema", schema);
    }

    private Map<String, Object> handleToolCall(Object id, JsonNode params) {
        if (!params.has("name") || !params.get("name").isTextual()) {
            return error(id, -32602, "Invalid params: missing tool name");
        }
        String name = params.get("name").asText();
        JsonNode args = params.has("arguments") ? params.get("arguments") : mapper.createObjectNode();

        BlueprintRequest req = parseBlueprintRequest(args);
        FoundryBundle bundle = orchestrator.generateBundle(req);

        try {
            String text = switch (name) {
                case "generate_enterprise_spec" -> bundle.sddMarkdown();
                case "run_architecture_council" -> mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bundle.council());
                case "compile_bpmn_workflow" -> bundle.bpmnXml();
                case "create_unifier_bp_mapping" -> mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bundle.unifierContract());
                case "publish_btp_odata_contract" -> mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bundle.sapBtpContract());
                case "audit_security_and_compliance" -> mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bundle.guardrails());
                default -> null;
            };
            if (text == null) {
                return error(id, -32602, "Unknown tool: " + name);
            }
            boolean isError = "audit_security_and_compliance".equals(name) && bundle.guardrails().blocked();
            return ok(id, Map.of(
                    "content", List.of(Map.of("type", "text", "text", text)),
                    "isError", isError
            ));
        } catch (Exception ex) {
            return error(id, -32603, "Tool execution error: " + ex.getMessage());
        }
    }

    private List<Map<String, Object>> resourceDefinitions() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (PresetBlueprint p : BlueprintPresets.all()) {
            list.add(Map.of(
                    "uri", "foundry://presets/" + p.id(),
                    "name", p.label(),
                    "description", p.summary(),
                    "mimeType", "application/json"
            ));
        }
        return list;
    }

    private Map<String, Object> handleResourceRead(Object id, JsonNode params) {
        String uri = params.has("uri") ? params.get("uri").asText() : "";
        for (PresetBlueprint p : BlueprintPresets.all()) {
            if (("foundry://presets/" + p.id()).equals(uri)) {
                try {
                    String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(p);
                    return ok(id, Map.of("contents", List.of(Map.of(
                            "uri", uri, "mimeType", "application/json", "text", json
                    ))));
                } catch (Exception e) {
                    return error(id, -32603, e.getMessage());
                }
            }
        }
        return error(id, -32602, "Resource not found: " + uri);
    }

    private List<Map<String, Object>> promptDefinitions() {
        return List.of(
                Map.of("name", "sdd-modernization-review",
                        "description", "Guide an AI agent through Guardrails -> SDD -> Council -> BPMN -> ERP contracts"),
                Map.of("name", "sap-unifier-saga-checklist",
                        "description", "Checklist for cross-ERP SAP BTP + Oracle Unifier Saga compensation & idempotency")
        );
    }

    private Map<String, Object> handlePromptGet(Object id, JsonNode params) {
        String name = params.has("name") ? params.get("name").asText() : "";
        String text = switch (name) {
            case "sdd-modernization-review" ->
                    "1. Run audit_security_and_compliance. 2. Run generate_enterprise_spec. 3. Run run_architecture_council. 4. Compile BPMN 2.0 XML and ERP contracts.";
            case "sap-unifier-saga-checklist" ->
                    "Verify: Idempotency-Key SHA-256 hash, Resilience4j circuit breaker, Transactional Outbox, Camunda compensation handler, XSUAA scope enforcement, and DLQ alerting.";
            default -> null;
        };
        if (text == null) {
            return error(id, -32602, "Prompt not found: " + name);
        }
        return ok(id, Map.of(
                "description", name,
                "messages", List.of(Map.of(
                        "role", "user",
                        "content", Map.of("type", "text", "text", text)
                ))
        ));
    }

    private BlueprintRequest parseBlueprintRequest(JsonNode args) {
        String title = args.hasNonNull("title") ? args.get("title").asText() : "Enterprise Workflow";
        String domain = args.hasNonNull("domain") ? args.get("domain").asText() : "EnterpriseOps";
        String requirement = args.hasNonNull("requirement") ? args.get("requirement").asText()
                : "Integrate enterprise workflow across target platforms with idempotency and audit logging.";
        List<TargetSystem> targets = new ArrayList<>();
        if (args.has("targets") && args.get("targets").isArray()) {
            for (JsonNode t : args.get("targets")) {
                try {
                    targets.add(TargetSystem.valueOf(t.asText()));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        if (targets.isEmpty()) {
            targets = List.of(TargetSystem.CAMUNDA_BPMN, TargetSystem.ORACLE_UNIFIER, TargetSystem.SAP_BTP, TargetSystem.KAFKA_OUTBOX);
        }
        boolean hitl = !args.has("requireHumanApproval") || args.get("requireHumanApproval").asBoolean(true);
        boolean idem = !args.has("requireIdempotency") || args.get("requireIdempotency").asBoolean(true);
        return new BlueprintRequest(title, domain, requirement, targets, hitl, idem);
    }

    private Object extractId(JsonNode idNode) {
        if (idNode.isNumber()) return idNode.numberValue();
        if (idNode.isTextual()) return idNode.asText();
        return null;
    }

    private Map<String, Object> ok(Object id, Object result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("jsonrpc", "2.0");
        map.put("id", id);
        map.put("result", result);
        return map;
    }

    private Map<String, Object> error(Object id, int code, String message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("jsonrpc", "2.0");
        map.put("id", id);
        map.put("error", Map.of("code", code, "message", message));
        return map;
    }
}

# Enterprise AI Foundry

> **MCP-Enabled Spec-Driven Enterprise AI Studio** — A flagship **3-module Java 21 / Spring Boot 3.4** monorepo uniting a **real Model Context Protocol (MCP) JSON-RPC 2.0 Server**, **AI Guardrails**, **4-Persona Architecture Council (ADR)**, **Camunda BPMN 2.0 Compiler**, **Oracle Unifier BP**, and **SAP BTP OData v4 / XSUAA / MTA**.

[![CI](https://github.com/abudhar/enterprise-ai-foundry/actions/workflows/ci.yml/badge.svg)](https://github.com/abudhar/enterprise-ai-foundry/actions/workflows/ci.yml)

---

## Why This Project Exists

Most AI demos stop at a single prompt wrapper. **Enterprise AI Foundry** turns **Spec-Driven Development (SDD)** into a real, verifiable, multi-module enterprise control plane — usable both from the **interactive Web Studio UI** and directly from **Claude Desktop / Cursor / Antigravity** over **MCP (JSON-RPC 2.0)**.

```mermaid
flowchart LR
    Client["MCP Client<br/>(Claude / Cursor / Antigravity)"] -->|JSON-RPC 2.0<br/>HTTP /mcp or stdio| MCP["foundry-mcp<br/>(6 Tools · Resources · Prompts)"]
    UI["Web Studio UI<br/>(Presets · Council · Playground)"] --> API["foundry-app<br/>(Spring Boot 3.4 · Flyway · Outbox)"]
    MCP --> Core["foundry-core<br/>(Pure Java 21 · Zero Spring)"]
    API --> Core
    Core --> G["GuardrailEngine<br/>(Prompt Injection + PII Masking)"]
    Core --> SDD["SddSpecEngine<br/>(PRD / BRD / DDD / TSD)"]
    Core --> C["ArchitectureCouncilEngine<br/>(4 Personas + ADR)"]
    Core --> BPMN["BpmnCompiler<br/>(Camunda BPMN 2.0 XML)"]
    Core --> ERP["Oracle Unifier BP +<br/>SAP BTP OData v4 / XSUAA"]
    API --> DB[("PostgreSQL / H2<br/>(foundry_runs + foundry_outbox)")]
```

---

## Multi-Module Architecture

```text
enterprise-ai-foundry/
├── foundry-core/     # Pure Java 21 domain: Guardrails, SDD, 4-Persona Council, BPMN 2.0, Unifier & SAP BTP
├── foundry-mcp/      # Real MCP JSON-RPC 2.0 Server (tools, resources, prompts; HTTP + stdio transports)
├── foundry-app/      # Spring Boot 3.4 API, Flyway V1, Transactional Outbox, OpenAPI & Web Studio UI
├── docs/             # Multi-Role Interview Guide & mcp-client-config.json
├── manifest.yml      # SAP BTP Cloud Foundry deployment descriptor
├── mta.yaml          # SAP BTP Multi-Target Application descriptor
├── xs-security.json  # XSUAA OAuth2 scopes & role templates
├── Dockerfile        # Multi-stage non-root JRE 21 image
└── docker-compose.yml# Full stack: foundry-app + PostgreSQL 16
```

---

## Real MCP Tools Exposed (`POST /mcp` & stdio)

| Tool | Purpose |
| --- | --- |
| `generate_enterprise_spec` | Generates PRD / BRD / DDD / TSD pack and derived workflow steps |
| `run_architecture_council` | Runs 4 opinionated architect personas & outputs an ADR + risk score |
| `compile_bpmn_workflow` | Compiles workflow steps into Camunda-importable **BPMN 2.0 XML** |
| `create_unifier_bp_mapping` | Maps requirements to **Oracle Unifier BP** JSON + validation rules |
| `publish_btp_odata_contract` | Produces **SAP BTP OData v4**, XSUAA scopes & MTA module snippet |
| `audit_security_and_compliance` | Blocks prompt injection & redacts raw PAN / Aadhaar / secrets |

Plus MCP **Resources** (`foundry://presets/*`) and **Prompts** (`sdd-modernization-review`, `sap-unifier-saga-checklist`).

---

## Quick Start

### Run All 3 Modules + Automated Tests
```bash
mvn -B verify
```

### Launch the Web Studio & Live MCP Playground
```bash
mvn -pl foundry-app spring-boot:run
```
- **Studio UI:** http://localhost:8080/
- **MCP HTTP Endpoint:** `POST http://localhost:8080/mcp`
- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **Health:** http://localhost:8080/actuator/health

### Run with PostgreSQL via Docker Compose
```bash
docker compose up --build
```

### Quick `curl` Test Against Live MCP Server
```bash
curl -s -X POST http://localhost:8080/mcp \
  -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/list"}' | jq
```

---

## One Project, 5 Target Roles
See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for how to demo this project for **Senior Java / Backend**, **AI / Agentic Architect**, **SAP BTP Developer**, **Camunda / Oracle Unifier**, and **Full-Stack Engineer** interviews.

## Author
**Mohammed Abudhar Ghifari** — [Portfolio](https://abudhar.github.io/resume/) · [LinkedIn](https://www.linkedin.com/in/abudhar-ghifari)

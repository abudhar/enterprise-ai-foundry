# Enterprise AI Foundry — Multi-Role Architecture & Interview Guide

This single multi-module platform is intentionally structured so you can speak to **5 distinct engineering roles** with real, runnable code:

| Target Role | What to Walk Through in This Repo |
| --- | --- |
| **Senior Java / Backend Engineer** | 3-module Maven reactor (`foundry-core` framework-free!), Flyway SQL migrations, SHA-256 run deduplication, Transactional Outbox (`foundry_outbox`), non-root multi-stage Dockerfile, CI |
| **AI / Agentic Systems Architect** | Real **MCP JSON-RPC 2.0 Server** (`FoundryMcpServer` — HTTP `POST /mcp` + stdio `FoundryMcpStdioMain`), 6 typed tools with JSON schemas, prompt-injection & PII redaction guardrails (`GuardrailEngine`), 4-persona Architecture Council & ADR |
| **SAP BTP / Integration Developer** | Cloud Foundry `manifest.yml`, Multi-Target Application `mta.yaml`, XSUAA scopes `xs-security.json`, Destination Service abstraction, OData v4 JSON envelope (`$metadata`, `@odata.count`, `value`) |
| **BPM / Oracle Unifier Engineer** | Camunda-compatible **BPMN 2.0 XML compiler** (`BpmnCompiler`) with service/user tasks & gateways, plus Oracle Primavera Unifier Business Process contract mapping & validation rules |
| **Full-Stack Engineer** | Built-in editorial Web Studio (`index.html`) with live preset switching, interactive pipeline view, 4-persona Council cards, live **MCP Playground**, and one-click `.zip` bundle download |

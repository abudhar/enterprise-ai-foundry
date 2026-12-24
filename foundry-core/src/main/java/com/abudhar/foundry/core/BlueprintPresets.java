package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.PresetBlueprint;
import com.abudhar.foundry.core.FoundryModels.TargetSystem;

import java.util.List;

public final class BlueprintPresets {
    private BlueprintPresets() {}

    public static List<PresetBlueprint> all() {
        return List.of(
                new PresetBlueprint(
                        "invoice-unifier-sap",
                        "Vendor Invoice: Unifier ↔ SAP S/4HANA ↔ Camunda",
                        "Cross-ERP invoice intake with human approval, Unifier BP posting, SAP BTP OData sync, and Kafka Outbox.",
                        new BlueprintRequest(
                                "Vendor Invoice Approval Hub",
                                "FinanceOperations",
                                "Receive vendor invoices from suppliers, validate tax/PO tolerances, route high-value exceptions through a Camunda approval task, create a cost record in Oracle Unifier, and post accounting documents to SAP S/4HANA via BTP Destination Service with full idempotency and auditability.",
                                List.of(TargetSystem.ORACLE_UNIFIER, TargetSystem.SAP_BTP, TargetSystem.CAMUNDA_BPMN, TargetSystem.KAFKA_OUTBOX),
                                true,
                                true
                        )
                ),
                new PresetBlueprint(
                        "bfsi-loan-onboarding",
                        "Commercial Loan Onboarding (Camunda + Outbox)",
                        "KYC, credit bureau scoring, manual underwriter fallback, and disbursement audit trail.",
                        new BlueprintRequest(
                                "Commercial Vehicle Loan Onboarding",
                                "LendingOrigination",
                                "Accept commercial loan applications, perform idempotent KYC and credit bureau verification with circuit-breaker fallback to underwriter review in Camunda BPMN, emit Kafka events via Transactional Outbox, and maintain immutable compliance audit history.",
                                List.of(TargetSystem.CAMUNDA_BPMN, TargetSystem.KAFKA_OUTBOX),
                                true,
                                true
                        )
                ),
                new PresetBlueprint(
                        "sap-btp-po-sync",
                        "Procurement PO Sync (SAP BTP + On-Prem ECC)",
                        "OData v4 extension service with XSUAA scopes and Cloud Connector routing.",
                        new BlueprintRequest(
                                "Procurement PO Sync Extension",
                                "Procurement",
                                "Expose an OData v4 purchase order API on SAP BTP Cloud Foundry secured with XSUAA scopes, syncing approved POs to on-premise ECC via Cloud Connector with dead-letter recovery and correlation tracing.",
                                List.of(TargetSystem.SAP_BTP, TargetSystem.KAFKA_OUTBOX),
                                false,
                                true
                        )
                )
        );
    }
}

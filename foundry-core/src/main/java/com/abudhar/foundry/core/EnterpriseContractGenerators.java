package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.BlueprintRequest;
import com.abudhar.foundry.core.FoundryModels.SapBtpContract;
import com.abudhar.foundry.core.FoundryModels.UnifierContract;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EnterpriseContractGenerators {

    public UnifierContract generateUnifier(BlueprintRequest req, String requestHash) {
        String bpName = req.domain().replaceAll("[^a-zA-Z0-9]", "_") + "_BP";
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("bp_name", bpName);
        payload.put("project_number", "PRJ-ENTERPRISE-01");
        payload.put("idempotency_key", requestHash.substring(0, 16));
        payload.put("status", req.requireHumanApproval() ? "Pending_Approval" : "Submitted");
        payload.put("currency", "INR");
        payload.put("line_items", List.of(Map.of(
                "cost_code", "CC-CORE-01",
                "description", req.title(),
                "quantity", 1,
                "unit_cost", 15000.00
        )));

        return new UnifierContract(
                bpName,
                "Idempotency-Key",
                payload,
                List.of(
                        "Require non-empty project_number and valid cost_code mapping",
                        "Reject duplicate submissions via SHA-256 idempotency hash",
                        "Isolate malformed CSV/Excel rows into partial-error report",
                        "Sync terminal status back to Camunda processInstanceId"
                )
        );
    }

    public SapBtpContract generateSapBtp(BlueprintRequest req) {
        String slug = req.domain().toLowerCase().replaceAll("[^a-z0-9]", "");
        if (slug.isEmpty()) slug = "enterprise";
        String odataPath = "/odata/v4/" + slug + "/Workflows";
        String scope = "$XSAPPNAME." + Character.toUpperCase(slug.charAt(0)) + slug.substring(1) + "Write";

        String xsuaa = """
                {
                  "xsappname": "foundry-%s",
                  "scopes": [{ "name": "%s", "description": "Execute %s integration" }]
                }""".formatted(slug, scope, req.title());

        String mta = """
                - name: %s-btp-module
                  type: java
                  requires:
                    - name: foundry-xsuaa
                    - name: foundry-destination
                    - name: foundry-connectivity""".formatted(slug);

        Map<String, Object> sampleOData = new LinkedHashMap<>();
        sampleOData.put("@odata.context", "$metadata#Workflows");
        sampleOData.put("@odata.count", 1);
        sampleOData.put("value", List.of(Map.of(
                "WorkflowId", "WF-450001",
                "Title", req.title(),
                "Destination", "S4HANA_CLOUD",
                "Status", "READY_FOR_SYNC"
        )));

        return new SapBtpContract(
                "S4HANA_CLOUD",
                odataPath,
                scope,
                xsuaa,
                mta,
                sampleOData
        );
    }
}

package com.abudhar.foundry.app;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FoundryAppIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generatesAndPersistsBlueprintWithDeduplication() throws Exception {
        String body = """
                {
                  "title": "Invoice Orchestration Hub",
                  "domain": "FinanceOps",
                  "requirement": "Approve vendor invoices via Camunda and sync to Unifier and SAP S/4HANA",
                  "targets": ["ORACLE_UNIFIER", "SAP_BTP", "CAMUNDA_BPMN", "KAFKA_OUTBOX"],
                  "requireHumanApproval": true,
                  "requireIdempotency": true
                }
                """;

        mockMvc.perform(post("/api/v1/foundry/generate")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.council.verdicts.length()").value(4))
                .andExpect(jsonPath("$.guardrails.blocked").value(false));

        // Repeat identical request — deduplicated by request_hash
        mockMvc.perform(post("/api/v1/foundry/generate")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/foundry/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void exposesLiveMcpJsonRpcEndpoint() throws Exception {
        mockMvc.perform(post("/mcp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tools.length()").value(6));
    }

    @Test
    void exportsDownloadableArtifactPackZip() throws Exception {
        String body = """
                {
                  "title": "PO Sync",
                  "domain": "Procurement",
                  "requirement": "Sync approved POs to SAP BTP",
                  "targets": ["SAP_BTP"],
                  "requireHumanApproval": false,
                  "requireIdempotency": true
                }
                """;
        mockMvc.perform(post("/api/v1/foundry/bundle")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".zip")));
    }
}

package com.abudhar.foundry.mcp;

import com.abudhar.foundry.core.FoundryOrchestrator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Stdio MCP transport entrypoint — allows direct connection from Claude Desktop,
 * Cursor, or Antigravity via mcp_config.json (see docs/mcp-client-config.json).
 */
public final class FoundryMcpStdioMain {
    private FoundryMcpStdioMain() {}

    public static void main(String[] args) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        FoundryMcpServer server = new FoundryMcpServer(new FoundryOrchestrator(), mapper);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(System.out, true, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                try {
                    JsonNode req = mapper.readTree(line);
                    Map<String, Object> resp = server.handle(req);
                    if (resp != null) {
                        writer.println(mapper.writeValueAsString(resp));
                    }
                } catch (Exception ex) {
                    writer.println(mapper.writeValueAsString(Map.of(
                            "jsonrpc", "2.0",
                            "id", null,
                            "error", Map.of("code", -32700, "message", "Parse error: " + ex.getMessage())
                    )));
                }
            }
        }
    }
}

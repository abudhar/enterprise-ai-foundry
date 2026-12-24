package com.abudhar.foundry.app.api;

import com.abudhar.foundry.mcp.FoundryMcpServer;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * HTTP JSON-RPC 2.0 endpoint for the Model Context Protocol (MCP) server.
 */
@RestController
@Tag(name = "MCP Server", description = "Real Model Context Protocol (JSON-RPC 2.0) endpoint exposing 6 tools, preset resources, and reusable prompts")
public class McpHttpController {

    private final FoundryMcpServer mcpServer;

    public McpHttpController(FoundryMcpServer mcpServer) {
        this.mcpServer = mcpServer;
    }

    @PostMapping("/mcp")
    @Operation(summary = "Invoke MCP JSON-RPC 2.0 methods (initialize, tools/list, tools/call, resources/list, prompts/list)")
    public ResponseEntity<?> handleRpc(@RequestBody JsonNode rpcRequest) {
        Map<String, Object> response = mcpServer.handle(rpcRequest);
        if (response == null) {
            return ResponseEntity.accepted().build();
        }
        return ResponseEntity.ok(response);
    }
}

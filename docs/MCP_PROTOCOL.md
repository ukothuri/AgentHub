# MCP Protocol Foundation (JSON-RPC 2.0)

## 1. Overview & Supported Protocol Revisions
AgentHub implements the Model Context Protocol (MCP) specification revision **`2024-11-05`**.
JSON-RPC 2.0 serves as the underlying wire protocol for all MCP client-server communication.

## 2. JSON-RPC Fundamentals & Responsibilities
- **JSON-RPC Responsibilities**: Message serialization/deserialization, structural invariants (e.g., `jsonrpc: "2.0"`, request vs notification distinction, result vs error exclusivity, ID correlation, and type-safe parameter encoding).
- **Transport Responsibilities (Deferred to B2)**: HTTP POST, SSE event streams, headers, connection state, and socket lifecycle.
- **Client Session Responsibilities (Deferred to Checkpoint C)**: Initialization handshake, capability negotiation, ping, tool discovery, and tool execution.

## 3. Message Structure & Concrete Examples

### A. Request
Used by the client to invoke remote methods (e.g., `initialize`, `tools/list`, `tools/call`).
```json
{
  "jsonrpc": "2.0",
  "method": "initialize",
  "params": {
    "protocolVersion": "2024-11-05",
    "capabilities": {}
  },
  "id": "req-1"
}
```

### B. Notification
A message sent without an `id` expecting no response (e.g., `notifications/initialized`).
```json
{
  "jsonrpc": "2.0",
  "method": "notifications/initialized"
}
```

### C. Successful Response
```json
{
  "jsonrpc": "2.0",
  "result": {
    "tools": []
  },
  "id": "req-1"
}
```

### D. Error Response
```json
{
  "jsonrpc": "2.0",
  "error": {
    "code": -32601,
    "message": "Method not found"
  },
  "id": 42
}
```

## 4. Standard Error Codes
- `-32700`: Parse error (invalid JSON)
- `-32600`: Invalid Request (not a valid JSON-RPC request object)
- `-32601`: Method not found
- `-32602`: Invalid params
- `-32603`: Internal JSON-RPC error

## 5. Serialization Strategy
Kotlinx Serialization with custom `JsonRpcIdSerializer` handles string, numeric, and null IDs polymorphically, while `JsonElement` preserves arbitrary tool parameters and result payloads without hardcoded data structures.

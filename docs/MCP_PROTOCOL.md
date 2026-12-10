# MCP Protocol Foundation (JSON-RPC 2.0 & Hardening)

## 1. Overview & Protocol Revision History
AgentHub implements the JSON-RPC 2.0 transport messaging foundation for the Model Context Protocol (MCP).

| Revision | Relevance to AgentHub |
| :--- | :--- |
| `2024-11-05` | Legacy HTTP+SSE (Out of scope) |
| `2025-03-26` | Introduced Streamable HTTP transport |
| `2025-06-18` | Subsequent protocol revision |
| `2025-11-25` | Earlier handshake-based protocol |
| `2026-07-28` | Current stable revision; per-request version negotiation |

**Version Negotiation**: During initialization, the client sends a single protocol version string in `params.protocolVersion` (not a list of supported versions). If the server selects an unsupported version, initialization fails.

## 2. JSON-RPC Responsibilities & Codec Architecture
- **`JsonRpcCodec`**: Centralizes production serialization and structural envelope validation (`jsonrpc == "2.0"`, required fields, request vs notification distinction, result vs error exclusivity) while preserving forward compatibility for legitimate extension fields.
- **`JsonRpcIdSerializer`**: Enforces strict ID validation, rejecting booleans, objects, arrays, and malformed numeric formats without swallowing decoder exceptions.

## 3. Message Structure & Examples

### A. Request
```json
{
  "jsonrpc": "2.0",
  "method": "initialize",
  "params": {
    "protocolVersion": "2025-03-26"
  },
  "id": "req-1"
}
```

### B. Notification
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
- `-32700`: Parse error
- `-32600`: Invalid Request
- `-32601`: Method not found
- `-32602`: Invalid params
- `-32603`: Internal error

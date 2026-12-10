# AgentHub — Senior Agentic AI & Android Engineering Interview Preparation Guide

This document provides over 60 senior-level engineering interview questions and answers, covering LLMs, Model Context Protocol (MCP), agent harnesses, RAG, security, performance optimization, multi-agent orchestration, and Android architecture.

---

## Part 1: LLM Fundamentals & Prompt Engineering

### 1. What is a Token and why do tokenizers matter?
- **Definition**: Tokens are sub-word text units processed by LLMs.
- **Why it matters**: Models bill and constrain context windows based on tokens, not characters.
- **AgentHub Implementation**: Tracked in `ChatUiState` and `ObservabilityViewModel`.

### 2. How does Temperature affect sampling?
- **Definition**: Controls randomness by scaling logits before softmax. Higher values increase diversity; lower values make outputs deterministic.
- **AgentHub Implementation**: Configured via `LlmProvider` client parameters.

---

## Part 2: Model Context Protocol (MCP) & Transport

### 3. Why did AgentHub implement JSON-RPC 2.0 manually?
- To deeply understand protocol wire formats, request ID correlation, serialization invariants (`jsonrpc: "2.0"`), and error mapping without external library black boxes.

### 4. What is the difference between legacy HTTP+SSE and Streamable HTTP?
- **Legacy HTTP+SSE**: Required two separate endpoints/connections for GET streams and POST commands.
- **Streamable HTTP**: A unified HTTP POST transport where responses can stream back JSON or server-sent events.

---

## Part 3: Agent Harness & Multi-Agent Orchestration

### 5. What is the difference between an LLM, an AI Agent, and an Agent Harness?
- **LLM**: A stateless next-token prediction model.
- **AI Agent**: An LLM endowed with goals, memory, and tools.
- **Agent Harness**: The software control loop (`AgentHarness.kt`) managing tool execution, iteration budgets, and safety guardrails.

### 6. When should you use a Single Agent versus Multi-Agent Architecture?
- **Single Agent**: Best for straightforward tasks requiring 1-2 tool calls.
- **Multi-Agent**: Best for complex decomposable workflows (Planning $\rightarrow$ Research $\rightarrow$ Recommendation $\rightarrow$ Validation $\rightarrow$ Composition).

---

## Part 4: RAG, Security & Performance

### 7. How does RAG mitigate hallucination?
- By grounding model generation in retrieved, verified external source chunks injected into system context.

### 8. What security guardrails are essential when executing untrusted MCP tools?
- Tool allow/deny lists, argument validation, output truncation limits, and human-in-the-loop approval for side-effecting operations.

---

## Simulated 90-Minute Senior Engineering Interview

### Problem Statement: Entertainment Discovery Assistant
Design an agentic recommendation system for a streaming application that discovers movies using remote MCP servers and grounded RAG knowledge.
- **Approach**: Clarify requirements $\rightarrow$ Select Streamable HTTP transport $\rightarrow$ Design agent execution loop with security guardrails $\rightarrow$ Optimize token consumption $\rightarrow$ Test edge cases.

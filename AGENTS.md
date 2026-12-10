# AGENTS.md — Coding Agent Instructions for AgentHub

This document provides persistent instructions for AI coding agents working on the AgentHub codebase.

## Core Directives

1. **Adhere to Clean Architecture & Modularization**:
   - `:core:mcp` must remain a pure Kotlin/JVM library with **zero** Android dependencies, zero Compose, zero Hilt, and zero Android ViewModels.
   - `:app` handles UI, presentation, Hilt DI, and navigation.
2. **Architecture Pattern**:
   - Use MVVM with Unidirectional Data Flow (UDF).
   - ViewModels expose immutable `UiState` via `StateFlow`.
   - UI actions are modeled as sealed interfaces (`UiAction`).
   - Use constructor injection for all dependencies.
3. **No Premature Abstractions**:
   - Do not add unnecessary use cases, base classes, or speculative managers.
   - Do not implement MCP networking or agent execution until explicitly requested by roadmap milestones.
4. **Testing & Quality**:
   - Write meaningful unit tests for ViewModel state transitions.
   - Ensure all modules build cleanly without compiler warnings or lint errors.

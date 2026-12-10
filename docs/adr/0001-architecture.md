# ADR 0001: Multi-Module Clean Architecture with MVVM + UDF

## Status
Accepted

## Context
AgentHub requires a robust, scalable foundation capable of supporting protocol clients (:core:mcp), future AI agent execution engines, and a reactive Android UI (Jetpack Compose & Material 3).

## Decision
1. **Multi-Module Separation**: Separate the core protocol library (`:core:mcp`) as a pure Kotlin/JVM module from the Android presentation module (`:app`). This guarantees zero coupling between protocol parsing and Android lifecycle or UI concerns.
2. **MVVM with UDF**: Adopt MVVM combined with Unidirectional Data Flow using immutable `UiState` data classes, `StateFlow`, and sealed `UiAction` interfaces.
3. **Dependency Injection**: Use Hilt for dependency injection across the Android application module.
4. **Lean Abstractions**: Avoid premature abstractions, heavy use-case wrappers, or speculative networking code until required by specific protocol and agent roadmap milestones.

## Consequences
- **Positive**: High testability of protocol and ViewModel logic, clear separation of concerns, future-proof for multiplatform or multi-module scaling.
- **Negative**: Initial setup requires multi-module Gradle configuration.

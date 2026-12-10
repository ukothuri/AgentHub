# AgentHub Architecture Overview

## 1. Modularization Strategy

AgentHub is structured into a clean, decoupled multi-module architecture:

- **`:core:mcp` (Pure Kotlin/JVM)**:
  - Responsible for Model Context Protocol (MCP) data structures, protocol messages, transport abstractions, and client sessions.
  - Independent of Android, Compose, and Hilt. Testable via standard JVM unit tests.
- **`:app` (Android Application)**:
  - Responsible for UI presentation (Jetpack Compose & Material 3), navigation, Hilt dependency injection, and hosting feature screens.

## 2. Presentation & State Management (MVVM + UDF)

- **Unidirectional Data Flow (UDF)**:
  - State flows down from ViewModel (`StateFlow<UiState>`) to Composables.
  - Actions flow up from UI via sealed interfaces (`UiAction`).
- **ViewModels**:
  - Annotated with `@HiltViewModel`.
  - Handle business logic coordination and expose reactive UI state.
  - Do not contain Android framework dependencies (`Context`, `Activity`), ensuring pure testability.

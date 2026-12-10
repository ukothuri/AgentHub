# AgentHub

AgentHub is a native Android application and extensible protocol library designed for Model Context Protocol (MCP) client interaction, AI agent orchestration, and tool execution.

## Architecture

- **Kotlin & Jetpack Compose with Material 3**: Modern, reactive declarative UI.
- **MVVM with Unidirectional Data Flow (UDF)**: Immutable `UiState` data classes, `StateFlow`, and sealed `UiAction` actions.
- **Clean Architecture Principles**: Strict separation of presentation, business logic, and infrastructure.
- **Multi-Module Structure**:
  - `:app`: Android application, presentation, navigation, and Hilt dependency injection.
  - `:core:mcp`: Pure Kotlin/JVM library for MCP protocol models, transport abstraction, and client session management. Completely independent of Android framework APIs.

## Tech Stack

- **Kotlin 2.0.21** with Coroutines & Flow
- **Jetpack Compose (BOM 2024.12.00)** & Material 3
- **Lifecycle & ViewModel Compose 2.8.7**
- **Hilt 2.52** for Dependency Injection
- **AGP 9.5.3** with built-in Kotlin support & KSP

## Getting Started

1. Open the project in Android Studio (AGP 9.5.3+ / Gradle 9.6.0+).
2. Sync project with Gradle files.
3. Run the app on an Android device or emulator (Min SDK 26, Target SDK 37).

# Chat Modes Definition

This document captures the definitions and behaviors of different chat modes as found in the `github-copilot-for-eclipse` project (specifically within `BuiltInChatMode.java`).

**Note:** The actual system prompts for these modes are not stored as static files in the workspace; they are managed by the server-side Copilot service. This document records their metadata, behavior rules, and UI mappings as defined in the codebase.

## Supported Modes

| Mode Name | Description | Tool Configuration | UI View | Source / Notes |
|-----------|-------------|-------------------|---------|---------------|
| **Ask**   | General-purpose conversational mode for coding assistance (Q&A). | No | Ask | Standard Q&A interaction without tool configuration. |
| **Agent** | Advanced autonomous mode with MCP tool integration for complex tasks. | Yes | Agent | Allows Copilot to perform actions like file operations, running commands, and external service integrations. |
| **Plan**  | Planning and task breakdown mode for complex development tasks. | No | Agent | Helps break down large tasks into actionable steps; uses the Agent UI but without tool configuration. |
| **Debugger**| Debugger mode (available for nightlies with JDT debugger support). | No | Agent | Specific to debugging workflows. |

## Technical Mapping & Logic

- **Tool Configuration**: Only allowed for `Agent` mode. 
- **UI View Routing**: 
  - `Ask` mode $\rightarrow$ uses the "Ask" view.
  - All other modes (`Plan`, `Agent`, `Debugger`) $\rightarrow$ use the "Agent" view.
- **Hand-off**: Supports hand-off configurations between agents with specific labels and prompts (see `ConversationMode.java`).

## References
- Source of truth for built-in definitions: `/github-copilot-for-eclipse/com.microsoft.copilot.eclipse.core/src/com/microsoft/copilot/eclipse/core/chat/BuiltInChatMode.java`

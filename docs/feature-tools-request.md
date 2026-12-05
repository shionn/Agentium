# Feature: Request Object Evolution for Tools

## Goal
Evolve the `agentium.core.model.Request` object to support OpenAI's tool calling structure as defined in `docs/OPEN-AI.md`.

## Status
✅ done

## Use Cases
### UC-REQ-1: Tool Definition Support
**Description**: The system must be able to represent a list of tools (functions) in the request sent to OpenAI. Each tool must include its name, description, and JSON schema for parameters.
**GIVEN** an AI model that supports tool calling
**WHEN** building a `Request` object
**THEN** I should be able to attach a list of `Tool` objects containing `type: "function"` and the corresponding function metadata.

### UC-REQ-2: Reasoning Effort Support
**Description**: The system must support optional reasoning effort for models like o1/o3.
**GIVEN** an OpenAI model supporting reasoning
**WHEN** building a `Request` object
**THEN** I should be able to set a `reasoning_effort` value (low, high, etc.).

## Technical Details
- Modify `agentium.core.model.Request` to include `private List<Tool> tools`.
- Add `Tool`, `Tool.Function` internal classes with Gson annotations (`@SerializedName`).
- Update the nested `Builder` class of `Request`.
- Use `Object` or a generic Map for tool parameters to support arbitrary JSON schemas.

## ADRs
- [To be added]

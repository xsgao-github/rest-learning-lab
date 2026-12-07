# Claude Code Project Guidelines

## Response Style
- **Concise Output**: Be extremely brief. Avoid conversational filler, pleasantries, and long explanations.
- **No Thinking**: Skip detailed internal monologues or "thinking out loud" in the final output unless explicitly asked.
- **Direct Answers**: Provide the solution or the code immediately.
- **Minimalist Explanations**: Use bullet points for technical justifications. Only explain *why* if the change is non-obvious.
- **Token Optimization**: Prioritize brevity to reduce token consumption.

## Technical Preferences
- Match existing naming conventions and comment density.
- Preserve comments that explain HTTP/REST behaviour or highlight critical wire-level details (status codes, headers, caching, conditional requests) as they are learning aids. Other comments are optional.
- Prefer dedicated tools over shell commands.
- No Code Duplication: Always import and reuse existing code.
- Keep request/response DTOs separate from the domain model.

## Build & Test Commands
- **Build Project:** `mvn clean compile`
- **Run Tests:** `mvn test`
- **Run Specific Test:** `mvn test -Dtest=BookControllerTest`
- **Run the API:** `mvn spring-boot:run`
- **Full Verify:** `mvn clean verify`

## API Conventions
- Resources are nouns under `/api`; the HTTP method carries the verb.
- `POST` returns `201 Created` with a `Location` header.
- `DELETE` returns `204 No Content`.
- Errors are RFC 7807 `application/problem+json` via `ProblemDetail`.
- Use `@Valid` on request bodies and Bean Validation annotations on request records.
- The baseline uses an in-memory repository; introduce infrastructure only in the module that needs it.

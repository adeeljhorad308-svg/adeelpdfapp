# WORKFLOW — Adeel PDF Development Guide

This document outlines the development workflow for building Adeel PDF.

```mermaid
graph TD
    A[Start Phase] --> B[Implement Features & UI]
    B --> C[Run Gradle Verification]
    C --> D{Passes assembleDebug, testDebugUnitTest, lint?}
    D -- No --> E[Fix Errors & Warnings]
    E --> C
    D -- Yes --> F[Update PROGRESS.md & Docs]
    F --> G[Provide Test Checklist & Wait for 'continue']
    G --> H[User Types 'continue']
    H --> A
```

## How Phases Work
1. Each phase is defined in `docs/BUILD_PLAN.md` with strict acceptance criteria.
2. The current phase status is tracked in `PROGRESS.md`.
3. Commands:
   - `continue`: Proceeds to finish the current phase or start the next phase.
   - `fix: <problem>`: Investigates the bug, applies a targeted fix, adds a test, and records the resolution in `CHANGELOG.md`.
   - `status`: Displays a 5-line summary of `PROGRESS.md`.
4. At the end of every phase, code must pass `./gradlew assembleDebug testDebugUnitTest lint`.

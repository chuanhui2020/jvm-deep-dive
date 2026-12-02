# Repository Guidelines

## Project Structure & Module Organization

The root `pom.xml` aggregates 22 standalone JDK 25 experiments under `labs/`. Each lab has its own Maven Wrapper, POM, Dockerfile and Kubernetes Job and can build outside this repository. Keep production code in the lab's `src/main/java/`, tests in `src/test/java/`, and fixtures in the corresponding `resources/` directory. Keep explanations in `docs/`, local development scripts in `scripts/`, and Minikube smoke manifests in `k8s/minikube/`.

## Build, Test, and Development Commands

Use a full JDK 25 for local development. Run `./mvnw test` or `./mvnw verify` from the root for all labs. On Windows use `./mvnw.cmd test` or `./mvnw.cmd verify`. To build a single lab, run its wrapper from its directory. Each lab README documents its JVM flags and run commands.

Use the Minikube instructions in `docs/PODS.md` for container experiments. For local PowerShell validation, run `./scripts/verify-labs.ps1` to check packaged entry points. Run `./scripts/verify-gc-evidence.ps1` after Maven verify to check evidence collection.

## Coding Style & Naming Conventions

For new Java code, use four-space indentation, lowercase package names, `UpperCamelCase` class names, `lowerCamelCase` methods and variables, and `UPPER_SNAKE_CASE` constants. Match public class names to filenames. Prefer descriptive experiment names such as `ClassLoadingDemo`. No formatter or linter is configured; introduce shared configuration before enforcing automated style checks.

## Testing Guidelines

Use JUnit Jupiter and name test classes `*Test.java`. Describe the behavior in test method names. Run JVM flag, OOM and thread experiments in bounded child JVMs. Keep assertions deterministic. Document the JDK, flags, reproduction steps, and expected observations for GC, timing and JIT experiments.

## Commit & Pull Request Guidelines

Use short, imperative commit subjects such as `Add class-loading experiment`. Keep commits focused. Pull requests should explain the purpose, affected experiments, validation commands and results, and any JDK requirements. Link related issues when applicable.

## Security & Configuration

Exclude credentials, machine-specific paths, generated `.class` files, and build output from version control. Document required environment variables with placeholder values.

# Persian Language Learning App

## Iteration 4 Distributed Architecture Requirements Specification

**Version:** 1.0  
**Date:** 16 November 2026

## 1. Purpose

This document specifies the fourth-iteration requirements for converting the Persian Language Learning App from a single-machine desktop application into a distributed client/server application using Java RMI. The Swing presentation layer shall run on a client machine, while the business logic layer and data access layer shall run on a server machine. The distributed version shall preserve the functional behaviour and scoring rules implemented in Iterations 1 through 3.

## 2. Scope

The iteration shall support:

- Running the Swing presentation layer on a client machine.
- Running the BLL and DAL on a server machine.
- Communicating between client and server through Java RMI.
- Transferring serializable DTOs through a shared remote contract.
- Keeping BOs, DAOs, model answers, evaluation rules, and persistence details on the server.
- Preserving all previously implemented administrator and learner workflows.
- Handling server unavailability, remote failures, invalid configuration, and incompatible requests without crashing the client.
- Testing remote contracts, serialization, server logic, client integration, concurrent access, and two-machine deployment.

The iteration does not introduce new learning content types, user roles, scoring algorithms, or authentication requirements.

## 3. Target Deployment

```text
Client machine                               Server machine
+--------------------------------+           +--------------------------------+
| Swing presentation layer       |           | RMI remote service facade      |
| Presentation controllers       |  Java RMI | Business logic layer           |
| Client-side DTO handling       | <-------> | Business objects               |
| Active response entry state    |           | Evaluation strategies          |
| Connection configuration       |           | Data access objects            |
+--------------------------------+           | Database / persistent storage  |
                                             +--------------------------------+

              Shared remote interfaces and DTO contracts
```

The BLL and DAL may run in the same server process or in separate modules on the same server machine. The client shall interact only with the remote business facade and shall not communicate directly with the DAL or database.

## 4. Key Terms

| Term | Meaning |
|---|---|
| Client | The process containing the Swing presentation layer, active response-entry state, and remote-service proxy. |
| Server | The process hosting the RMI facade, BLL, BOs, evaluation strategies, DAOs, and persistence resources. |
| Remote facade | The coarse-grained RMI service through which the client invokes business operations. |
| Remote contract | A shared Java interface extending `java.rmi.Remote`; each remote operation declares `RemoteException`. |
| DTO | A serializable data transfer object used to carry data across the client/server boundary. |
| Exercise presentation DTO | A DTO containing question prompts and response-entry data but no correct or model answers. |
| Exercise submission DTO | A DTO containing the chapter, question identifiers, and learner responses confirmed for evaluation. |
| Exercise result DTO | A DTO containing server-calculated scores and corrective feedback returned after submission. |
| BO | A server-side business object containing domain state or behaviour. |
| DAO | A server-side data access object responsible for persistence operations. |
| Transport failure | A failure caused by connection, registry, serialization, server availability, or another remote communication problem. |
| Functional parity | Preservation of the externally observable behaviour specified in Iterations 1 through 3. |

## 5. Architectural Requirements

### 5.1 Distribution Boundary

- **AR-DB-01:** The Swing presentation layer shall execute in the client process.
- **AR-DB-02:** The BLL and all authoritative evaluation strategies shall execute in the server process.
- **AR-DB-03:** The DAL and persistent data store shall be accessible only from the server process.
- **AR-DB-04:** The client shall not instantiate or invoke a DAO.
- **AR-DB-05:** The client shall not open a database connection or read or write persistence files directly.
- **AR-DB-06:** Business validation and scoring rules shall be enforced by the server even when the client performs convenience validation.
- **AR-DB-07:** Business objects shall not cross the remote boundary.
- **AR-DB-08:** Swing components, presentation models, database entities, connections, statements, result sets, and DAO implementations shall not cross the remote boundary.
- **AR-DB-09:** The server shall define transaction boundaries around business operations that modify persistent data.
- **AR-DB-10:** The client may retain responses for the active unsubmitted attempt, but only the server shall calculate authoritative question and overall scores.

### 5.2 Shared Remote Contracts and DTOs

- **AR-RC-01:** The shared contract module shall contain only remote interfaces, DTOs, contract-level enumerations, and contract-safe exception data.
- **AR-RC-02:** Every remote service interface shall extend `java.rmi.Remote`.
- **AR-RC-03:** Every remote operation shall declare `java.rmi.RemoteException`.
- **AR-RC-04:** Every DTO transferred through RMI shall implement `java.io.Serializable` and declare an explicit `serialVersionUID`.
- **AR-RC-05:** Every object reachable from a transferred DTO shall also be serializable.
- **AR-RC-06:** Exercise presentation DTOs shall omit correct options, correct matching pairs, model answers, and accepted alternatives.
- **AR-RC-07:** Exercise submission DTOs shall identify questions and carry learner responses without carrying server-side evaluation implementations.
- **AR-RC-08:** Exercise result DTOs may contain model answers and corrective feedback only after server evaluation of a confirmed submission.
- **AR-RC-09:** The client and server shall share stable identifiers for chapters, glossary entries, questions, options, pairs, and results within a request.
- **AR-RC-10:** The server shall reject a submission containing unknown, duplicate, or chapter-inconsistent identifiers.
- **AR-RC-11:** The server shall not trust client-supplied scores, correct-answer flags, or model answers.
- **AR-RC-12:** The client and server shall expose or log compatible application-contract versions during connection establishment.

### 5.3 RMI Server and Business Facade

- **AR-SV-01:** The server shall create or connect to an RMI registry using a configurable port.
- **AR-SV-02:** The server shall bind the Persian-learning business facade under a configurable service name.
- **AR-SV-03:** The remote facade shall delegate business operations to the BLL rather than implement persistence or scoring logic itself.
- **AR-SV-04:** The BLL shall use BOs, evaluation strategies, and DAOs on the server to complete business operations.
- **AR-SV-05:** The server shall map BOs and persistence results to DTOs before returning data to the client.
- **AR-SV-06:** The server shall map incoming DTOs to validated server-side commands or BO data before persistence or evaluation.
- **AR-SV-07:** The server shall reject invalid input with a structured business or validation failure that the client can present without interpreting server internals.
- **AR-SV-08:** Server-side exceptions and logs shall retain diagnostic details while remote responses avoid exposing database credentials, SQL text, file paths, or stack traces.
- **AR-SV-09:** The server shall release database and other persistence resources after each operation.
- **AR-SV-10:** The server shall support graceful startup and shutdown without corrupting persistent content.
- **AR-SV-11:** The server's advertised hostname and exported remote-object port shall be configurable so a client on another machine can reach the bound service through the classroom network and firewall.

### 5.4 Swing Client and Remote Integration

- **AR-CL-01:** The client shall locate the remote facade using a configurable server host, registry port, and service name.
- **AR-CL-02:** Network coordinates shall not be hard-coded in presentation classes.
- **AR-CL-03:** Presentation controllers shall invoke an application-level client gateway rather than invoke RMI registry operations directly.
- **AR-CL-04:** The client gateway shall hide remote lookup and transport details from Swing views.
- **AR-CL-05:** The client shall convert remote DTOs into presentation state without constructing server-side BOs, evaluation strategies, or DAOs.
- **AR-CL-06:** Long-running remote operations shall not block the Swing event-dispatch thread.
- **AR-CL-07:** Swing updates resulting from remote completion shall occur on the event-dispatch thread.
- **AR-CL-08:** The client shall preserve unsaved administrator input and active learner responses when a recoverable remote failure occurs.
- **AR-CL-09:** The client shall provide an explicit reconnect or retry action after connection failure.
- **AR-CL-10:** The client shall not automatically repeat a state-changing operation or exercise submission unless the operation is known to be safe and idempotent.
- **AR-CL-11:** While a submission outcome is unknown because of transport failure, the client shall identify that state and shall not display a fabricated or partial result.

### 5.5 Persian-Learning Functional Parity

- **AR-FP-01:** The remote facade shall support administration of chapters, chapter structures, instructional content, and glossaries.
- **AR-FP-02:** The remote facade shall support administration of multiple-choice, vocabulary-matching, sentence-completion, translation, and Persian-typing questions.
- **AR-FP-03:** Learner chapter lists, chapter content, component order, and glossaries shall be obtained through the remote facade.
- **AR-FP-04:** Exercise presentation data shall be obtained through the remote facade without exposing correct or model answers before submission.
- **AR-FP-05:** The client shall submit confirmed responses to the server for authoritative evaluation.
- **AR-FP-06:** Multiple-choice, vocabulary-matching, sentence-completion, translation, and Persian-typing evaluation shall execute in the server BLL.
- **AR-FP-07:** Text normalization, smoothed sentence-level BLEU, normalized Levenshtein similarity, unanswered-question handling, question scoring, equal weighting, and overall-score calculation shall execute on the server.
- **AR-FP-08:** The client shall not independently calculate or override authoritative scores.
- **AR-FP-09:** The server shall return complete result and corrective-feedback DTOs only after successful evaluation.
- **AR-FP-10:** A client/server deployment shall produce the same valid scores and externally observable behaviour as the single-machine application for equivalent content and responses.

### 5.6 Failure Handling

- **AR-FH-01:** A transport failure shall produce an understandable message without crashing the client.
- **AR-FH-02:** The client shall distinguish validation failures, business failures, and transport failures.
- **AR-FH-03:** If a content-management request fails before confirmation, the client shall retain editable administrator input where practicable.
- **AR-FH-04:** If a read operation fails, the client may retain already retrieved content but shall identify it as potentially stale.
- **AR-FH-05:** If exercise retrieval fails, the client shall not construct an incomplete exercise from partial data.
- **AR-FH-06:** If exercise submission fails before reaching the server, the client shall preserve the confirmed responses and permit an explicit retry.
- **AR-FH-07:** If the client cannot determine whether a submission reached the server, it shall report an unknown outcome and shall not automatically resubmit.
- **AR-FH-08:** A failed state-changing request shall not leave a partial persistent update.
- **AR-FH-09:** The client shall disable or reject new server-dependent operations while no valid remote connection is available.
- **AR-FH-10:** Server logs shall record sufficient context to diagnose failures without recording passwords or unnecessary complete learner responses.

### 5.7 Concurrent Clients and Data Integrity

- **AR-CC-01:** The server shall support at least four simultaneously connected classroom clients.
- **AR-CC-02:** Shared server components shall not use unsafe mutable state across client requests.
- **AR-CC-03:** Concurrent writes shall not corrupt chapters, components, glossaries, questions, options, pairs, or accepted answers.
- **AR-CC-04:** A conflicting content update shall fail with a clear business response rather than silently overwrite a newer confirmed update.
- **AR-CC-05:** Separate learner submissions shall be evaluated independently and shall not share mutable attempt state.
- **AR-CC-06:** One client's active responses or results shall never be returned to another client.
- **AR-CC-07:** A client shall refresh affected administration data after completing or detecting a conflicting mutation.

### 5.8 Configuration and Deployment

- **AR-DP-01:** The server host, registry port, and service name shall be configurable without recompiling the client.
- **AR-DP-02:** Database location and credentials shall be server configuration and shall not be distributed with the client.
- **AR-DP-03:** Client and server configuration errors shall be detected at startup or first connection and reported clearly.
- **AR-DP-04:** The iteration shall produce separate runnable client and server artifacts and a shared contract artifact.
- **AR-DP-05:** The iteration shall include instructions for starting the server before clients, configuring network coordinates, and verifying connectivity.
- **AR-DP-06:** The deployment guide shall include local-machine and two-machine execution procedures.
- **AR-DP-07:** The deployment guide shall identify any required firewall rule for the configured RMI registry and service ports.
- **AR-DP-08:** The server shall report successful registry binding and readiness without exposing secrets.

## 6. Non-Functional Requirements

### 6.1 Reliability

- **NFR-RL-01:** A transport failure shall not corrupt persistent content or question data.
- **NFR-RL-02:** A client failure shall not terminate the server or other connected clients.
- **NFR-RL-03:** A malformed or invalid client request shall not terminate the remote service.
- **NFR-RL-04:** Restarting the server shall preserve all previously committed chapters, glossaries, and questions.
- **NFR-RL-05:** Repeating evaluation with the same stored questions and confirmed responses shall produce the same scores after server restart.
- **NFR-RL-06:** A failed or unknown submission outcome shall never be displayed as a successful completed result.

### 6.2 Performance and Responsiveness

- **NFR-PF-01:** On a typical laboratory local-area network, ordinary remote administration, browse, and detail operations should complete within three seconds under normal classroom-sized data.
- **NFR-PF-02:** Exercise retrieval should complete within three seconds for an exercise containing up to 100 questions.
- **NFR-PF-03:** Remote evaluation and result generation should complete within three seconds for an exercise containing up to 100 questions.
- **NFR-PF-04:** The Swing client shall remain responsive while awaiting a remote response.
- **NFR-PF-05:** Remote methods should return task-oriented DTOs and shall avoid unnecessary per-question network round trips.

### 6.3 Maintainability and Testability

- **NFR-MT-01:** Presentation code shall depend on a client gateway contract rather than concrete RMI lookup code.
- **NFR-MT-02:** The RMI facade shall depend on BLL contracts rather than concrete presentation or DAO classes.
- **NFR-MT-03:** DTO mapping, answer hiding, remote delegation, connection handling, failure translation, and result mapping shall be independently testable.
- **NFR-MT-04:** Server evaluation strategies shall remain independently testable without RMI or Swing.
- **NFR-MT-05:** Client controllers shall be testable using hand-written gateway or remote-service stubs.

## 7. Engineering Work Packages

| ID | Work package | Assigned member | Summary |
|---|---|---|---|
| WP-01 | Define remote contracts and DTOs | Member 1 | Create shared remote interfaces, serializable DTOs, mappings, and contract tests. |
| WP-02 | Build the RMI server and host BLL/DAL | Member 2 | Bind the remote facade, delegate to BLL/DAOs/evaluators, enforce transactions, and map failures. |
| WP-03 | Integrate the Swing client with RMI | Member 3 | Add the client gateway, asynchronous calls, DTO presentation mapping, response preservation, and reconnect behaviour. |
| WP-04 | Package, deploy, and verify the distributed system | Member 4 | Configure artifacts, handle distributed failures, test concurrency, and verify two-machine deployment. |

## 8. Detailed Work Packages

### WP-01: Define Remote Contracts and DTOs

**Deliverables:**

- Shared contract module containing the Persian-learning remote facade and DTOs.
- Serializable DTOs for chapter administration, content, glossaries, question authoring, exercise presentation, submission, results, and feedback.
- Separate presentation and submission representations that do not expose correct answers before submission.
- BO-to-DTO, DTO-to-command, submission, and result mapping contracts.
- Contract-version representation.
- JUnit 5 serialization round-trip, DTO graph, answer-hiding, mapping, and interface-signature tests.

**Completion criteria:** The client and server compile against the same shared contract; representative DTO graphs serialize and deserialize without data loss; presentation DTOs contain no correct answers; the contract contains no Swing, DAO, database, evaluation-strategy implementation, or server-only BO dependency.

### WP-02: Build the RMI Server and Host BLL/DAL

**Deliverables:**

- Server bootstrap and configurable RMI registry binding.
- Remote facade implementation delegating to existing administration, retrieval, and evaluation BLL operations.
- Server-side DTO mapping, validation, transactions, scoring, and failure translation.
- Authoritative execution of normalization, BLEU, Levenshtein, question scoring, and overall scoring.
- Resource cleanup, diagnostic logging, and graceful shutdown.
- JUnit 5 server-delegation, mapping, validation, scoring, transaction, and failure tests using custom stubs where isolation is needed.

**Completion criteria:** The server starts independently, binds the configured service, completes representative remote reads and writes, evaluates a mixed exercise correctly, and does not expose correct answers prematurely, persistence resources, or internal exceptions.

### WP-03: Integrate the Swing Client with RMI

**Deliverables:**

- Configurable RMI connection and lookup gateway.
- Presentation controllers refactored to use remote business operations through the gateway.
- Asynchronous remote invocation that keeps Swing responsive.
- DTO-to-presentation mapping for administration, reading, exercise entry, submission, and results.
- Preservation of administrator input and active learner responses across recoverable failures.
- Error messages, unknown-submission handling, stale-data indication, and reconnect action.
- JUnit 5 client-controller, gateway, mapping, response-preservation, EDT, and failure-handling tests using hand-written remote-service stubs.

**Completion criteria:** The Swing client runs without direct BLL, evaluator, DAO, or database access; representative administrator and learner workflows operate through the remote facade; remote failure does not crash the client, expose correct answers, fabricate results, or silently discard editable input.

### WP-04: Package, Deploy, and Verify the Distributed System

**Deliverables:**

- Separate client, server, and shared-contract artifacts.
- Externalized client and server configuration.
- Local and two-machine deployment guide.
- Integration tests for registry lookup, remote calls, serialization, server restart, invalid configuration, connectivity loss, unknown submission outcomes, and concurrent clients.
- Functional-parity and score-parity verification for all 12 existing use cases.

**Completion criteria:** The system runs with Swing on one machine and the RMI facade, BLL, evaluation strategies, DAL, and data store on another; four clients can connect without data or attempt-state leakage; all functional-parity, score-parity, and automated tests pass.

## 9. Work-Package Dependencies

```text
WP-01 Remote contracts and DTOs
  +-- WP-02 RMI server and BLL/DAL hosting
  +-- WP-03 Swing client remote integration
        +-- WP-04 Packaging, deployment, and distributed verification
WP-02 ----------------------------------------------+
```

WP-01 establishes the shared boundary first. WP-02 and WP-03 may then proceed in parallel against that contract. WP-04 integrates and verifies the completed client and server.

## 10. Iteration 4 Plan

**Goal:** Distribute the completed application across a Swing client and an RMI server while preserving all functional and scoring behaviour.

| Order | Team member | Work package | Deliverable |
|---:|---|---|---|
| 1 | Member 1 | WP-01: Define remote contracts and DTOs | Shared RMI interfaces, serializable DTOs, answer-safe exercise contracts, mappings, and contract tests. |
| 2 | Member 2 | WP-02: Build the RMI server and host BLL/DAL | Configurable RMI service backed by server-side BLL, evaluators, and DAL. |
| 3 | Member 3 | WP-03: Integrate the Swing client with RMI | Responsive gateway integration, response preservation, result mapping, and failure handling. |
| 4 | Member 4 | WP-04: Package, deploy, and verify | Separate artifacts, configuration, deployment guide, and distributed integration tests. |

Each member is assigned exactly one engineering work package.

## 11. Testing Responsibilities

Each member shall implement and maintain the tests for the assigned work package.

- Unit tests shall use JUnit 5.
- Hand-written stubs shall be used when a remote service, BLL, DAO, evaluation strategy, or other collaborator must be isolated.
- Mockito and other mocking frameworks shall not be used.
- DTO tests shall cover serialization round trips, null and optional fields, collections, Persian and Urdu Unicode text, alternative answers, response variants, and incompatible contract versions.
- Contract tests shall verify that exercise presentation DTOs do not expose correct answers and that the server rejects client-supplied scores or answer flags.
- Server tests shall cover delegation, validation, transactions, resource cleanup, exception translation, all five evaluation strategies, mixed exercises, and concurrent requests.
- Client tests shall cover lookup success and failure, remote success and failure, EDT-safe completion, administrator-input preservation, active-response preservation, unknown submission outcomes, reconnect, and prevention of unsafe automatic retries.
- Integration tests shall cover localhost deployment and deployment across two machines.
- Integration tests shall cover invalid host, invalid port, absent registry, absent binding, server shutdown, server restart, serialization failure, connectivity loss, and submission-time failure.
- Concurrent integration tests shall use at least four clients and cover reads, nonconflicting administration, conflicting writes, separate attempts, and prevention of response or result leakage.
- Functional-parity tests shall exercise all 12 previously completed use cases through the remote boundary.
- Score-parity tests shall compare local and remote results for multiple-choice, matching, sentence-completion, translation, Persian-typing, unanswered, and mixed-question attempts.
- All unit tests from Iterations 1 through 3 shall continue to pass.

## 12. Acceptance Criteria

Iteration 4 shall be accepted when all of the following are demonstrated:

1. The Swing client runs on a machine without direct access to the database, DAL, BOs, or evaluation-strategy implementations.
2. The RMI server, BLL, evaluation strategies, DAL, and persistent data run on another machine.
3. The client obtains all business data and performs all mutations and evaluations through the remote facade.
4. Remote interfaces and DTOs reside in a shared contract artifact and contain no presentation or persistence implementation dependency.
5. Every transferred DTO graph serializes and deserializes without loss of required Persian, Urdu, question, response, or result data.
6. Exercise presentation DTOs do not expose correct options, correct pairs, model answers, or accepted alternatives before submission.
7. All 12 existing Persian-learning use cases retain their specified externally observable behaviour through RMI.
8. Remote and local evaluation produce identical scores for equivalent stored questions and confirmed responses.
9. Normalization, BLEU, Levenshtein, question scoring, and overall scoring execute authoritatively on the server.
10. Remote calls do not freeze the Swing interface.
11. Registry, connection, serialization, compatibility, and server failures produce understandable messages without crashing the client.
12. Failed or uncertain submissions do not produce fabricated results, unsafe automatic resubmission, or loss of active responses.
13. Failed state-changing operations do not produce partial persistent updates or false success messages.
14. Four simultaneous clients can perform representative operations without corrupting data or sharing attempt state.
15. Separate client, server, and shared-contract artifacts can be configured and launched by following the deployment guide.
16. JUnit 5 unit, contract, integration, concurrency, functional-parity, and score-parity tests pass without Mockito or another mocking framework.
17. The complete Iterations 1 through 4 test suite passes.

## 13. Assumptions

- Iterations 1 through 3 have produced a working single-machine application and passing test suite.
- The BLL and DAL are allowed to run on the same server machine.
- Client and server machines can reach each other over the classroom network and use the configured RMI ports.
- Authentication, encryption, internet-facing deployment, and operation across untrusted networks are outside this iteration's scope.
- Learner accounts and persistent attempt history remain outside scope; active responses are local to the current client session until submission.
- The deployment is evaluated with classroom-sized data and at least four simultaneous clients.

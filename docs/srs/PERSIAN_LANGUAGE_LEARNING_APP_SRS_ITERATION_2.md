# Persian Language Learning App

## Iteration 2 Software Requirements Specification

**Version:** 1.0  
**Date:** 16 November 2026

## 1. Purpose

This document specifies the second-iteration requirements for authoring chapter exercises in the Persian Language Learning App. The iteration enables an administrator to configure and maintain multiple-choice, vocabulary-matching, sentence-completion, and translation questions for chapters created in Iteration 1.

Only functionality assigned to Iteration 2 is specified in this document.

## 2. Scope

The iteration shall support:

- Selecting which of the Iteration 2 exercise types are used by a chapter.
- Creating, viewing, editing, deleting, and reordering questions.
- Maintaining multiple-choice prompts, options, and correct selections.
- Maintaining vocabulary-matching prompts and correct pairs.
- Maintaining incomplete sentences and accepted completions.
- Maintaining translation source text, model translations, and alternative accepted translations.
- Persisting exercise-authoring data between application sessions.

### 2.1 Iteration 1 Prerequisite

This iteration assumes that valid chapters, chapter structures, instructional content, and glossaries already exist. Every question created in this iteration belongs to an existing chapter.

## 3. Actor

### 3.1 Administrator

The administrator selects exercise types for a chapter and prepares the questions, options, pairs, model answers, and accepted alternatives. The administrator is responsible for the linguistic correctness and educational suitability of all entered exercise content.

Authentication and account management are outside this iteration's scope. Entry into the administration area is therefore treated as a precondition rather than a separate use case.

## 4. Key Terms

| Term | Meaning |
|---|---|
| Exercise configuration | The exercise types selected for a particular chapter. |
| Question | An administrator-authored exercise item belonging to one chapter and one exercise type. |
| Multiple-choice question | A prompt with at least two options and exactly one administrator-identified correct option. |
| Vocabulary-matching question | A prompt with two related lists whose items form administrator-defined correct pairs. |
| Sentence-completion question | An incomplete sentence with one required model completion and optional accepted alternatives. |
| Translation question | Source text with one required model translation and optional accepted alternatives. |
| Model answer | The required correct answer supplied by the administrator. |
| Accepted answer | A model answer or an additional answer that is recorded as acceptable. |
| Question order | The saved sequence in which a chapter's questions are arranged. |

## 5. Functional Requirements

### 5.1 Exercise Configuration and Common Question Management

- **FR-EX-01:** The application shall support the following exercise types in this iteration:
  - Multiple-choice questions
  - Vocabulary-matching questions
  - Sentence-completion questions
  - Translation questions
- **FR-EX-02:** The administrator shall decide which supported exercise types are used in each chapter.
- **FR-EX-03:** A chapter may use any subset of the supported exercise types.
- **FR-EX-04:** The absence of one supported exercise type from a chapter shall not prevent the use of the other supported types.
- **FR-EX-05:** The administrator shall be able to add a question to an existing chapter.
- **FR-EX-06:** The administrator shall be able to list and view the questions belonging to a chapter.
- **FR-EX-07:** The administrator shall be able to edit a question.
- **FR-EX-08:** The administrator shall be able to delete a question after confirming the operation.
- **FR-EX-09:** The administrator shall provide a correct or model answer for every question.
- **FR-EX-10:** The administrator may provide additional accepted answers for sentence-completion and translation questions.
- **FR-EX-11:** The administrator shall be able to arrange questions in a saved order.
- **FR-EX-12:** Each question shall belong to exactly one chapter and exactly one exercise type.
- **FR-EX-13:** Exercise configuration and question data shall remain available after the application restarts.

### 5.2 Multiple-Choice Question Management

- **FR-MC-01:** A multiple-choice question shall contain a nonblank prompt.
- **FR-MC-02:** A multiple-choice question shall contain at least two distinct, nonblank answer options.
- **FR-MC-03:** The administrator shall identify exactly one option as the correct answer.
- **FR-MC-04:** The administrator shall be able to add, view, edit, delete, and reorder answer options before saving the question.
- **FR-MC-05:** Editing the options shall not silently change which option is marked correct.

### 5.3 Vocabulary-Matching Question Management

- **FR-VM-01:** A vocabulary-matching question shall contain a nonblank prompt.
- **FR-VM-02:** A vocabulary-matching question shall contain at least two complete correct pairs.
- **FR-VM-03:** Each pair shall contain a nonblank item on both sides.
- **FR-VM-04:** The administrator shall be able to add, view, edit, delete, and reorder pairs.
- **FR-VM-05:** The application shall reject duplicate or conflicting pair data that would make the intended matching ambiguous.
- **FR-VM-06:** The administrator may use vocabulary from the selected chapter's existing glossary when preparing pairs.

### 5.4 Sentence-Completion Question Management

- **FR-SC-01:** A sentence-completion question shall contain a nonblank incomplete sentence.
- **FR-SC-02:** The incomplete sentence shall clearly identify the position of the missing text.
- **FR-SC-03:** The administrator shall provide one required, nonblank model completion.
- **FR-SC-04:** The administrator may add one or more nonblank alternative accepted completions.
- **FR-SC-05:** The administrator shall be able to view, edit, reorder, and delete alternative accepted completions.
- **FR-SC-06:** The application shall prevent duplicate accepted completions within the same question.

### 5.5 Translation Question Management

- **FR-TR-01:** A translation question shall contain nonblank source text.
- **FR-TR-02:** The administrator shall provide one required, nonblank model translation.
- **FR-TR-03:** The administrator may add one or more nonblank alternative accepted translations.
- **FR-TR-04:** The administrator shall be able to view, edit, reorder, and delete alternative accepted translations.
- **FR-TR-05:** The application shall prevent duplicate accepted translations within the same question.
- **FR-TR-06:** Persian and Urdu source text and translations shall be preserved without character loss or substitution.

## 6. Data Requirements

### 6.1 Chapter Exercise Configuration

- Parent chapter identifier
- Selected exercise types

### 6.2 Common Question Data

- Unique identifier
- Parent chapter identifier
- Exercise type
- Display order
- Prompt

### 6.3 Multiple-Choice Data

- Parent question identifier
- Ordered answer options
- Correct option identifier

### 6.4 Vocabulary-Matching Data

- Parent question identifier
- Ordered correct pairs
- Left item and right item for each pair

### 6.5 Sentence-Completion Data

- Parent question identifier
- Incomplete sentence
- Required model completion
- Optional ordered alternative accepted completions

### 6.6 Translation Data

- Parent question identifier
- Source text
- Required model translation
- Optional ordered alternative accepted translations

## 7. Validation and Business Rules

- **BR-01:** A question shall not be saved without an existing parent chapter.
- **BR-02:** A question shall belong to exactly one exercise type supported by this iteration.
- **BR-03:** A question prompt shall not be blank.
- **BR-04:** Question display order shall be unique within the saved sequence for its chapter.
- **BR-05:** A multiple-choice question shall contain at least two distinct, nonblank options and exactly one correct option.
- **BR-06:** A vocabulary-matching question shall contain at least two complete, unambiguous pairs.
- **BR-07:** A sentence-completion question shall identify a missing-text position and contain a required model completion.
- **BR-08:** A translation question shall contain source text and a required model translation.
- **BR-09:** Accepted completions or translations shall not be blank or duplicated within the same question.
- **BR-10:** The required model answer shall be retained among the answers recorded for its question.
- **BR-11:** The application shall request confirmation before deleting a question, option, pair, or accepted alternative.
- **BR-12:** Deleting a question shall also delete its options, pairs, model answer, and accepted alternatives.
- **BR-13:** A deletion confirmation shall identify dependent question data that will be removed.
- **BR-14:** A failed validation shall not create a partial or malformed question.
- **BR-15:** A failed edit shall not replace the last valid saved version.
- **BR-16:** The application shall reject invalid data with a clear message and preserve the administrator's entered data where practicable.

## 8. Non-Functional Requirements

### 8.1 Usability and Language Support

- **NFR-US-01:** Administration controls and messages shall be understandable to Urdu-speaking users.
- **NFR-US-02:** Persian and Urdu question content shall support right-to-left display and text entry.
- **NFR-US-03:** Mixed Persian, Urdu, numbers, blank markers, and punctuation shall remain readable and correctly ordered.
- **NFR-US-04:** The application shall use legible fonts capable of displaying all required Persian and Urdu characters.
- **NFR-US-05:** Common actions shall have clear labels, and destructive actions shall require confirmation.
- **NFR-US-06:** Validation errors shall identify the affected field and explain how the administrator can correct it.
- **NFR-US-07:** The selected chapter and exercise type shall remain visible while questions are being managed.

### 8.2 Reliability and Data Integrity

- **NFR-RL-01:** Saved exercise configurations, questions, options, pairs, model answers, and accepted alternatives shall remain available after the application restarts.
- **NFR-RL-02:** A failed validation shall not create partial question data.
- **NFR-RL-03:** Confirmed question deletion shall not leave orphaned options, pairs, or accepted alternatives.
- **NFR-RL-04:** Question-management operations shall not modify the selected chapter's instructional content or glossary.
- **NFR-RL-05:** Reopening an unchanged question shall preserve its type, content, correct answer, alternatives, and order.

### 8.3 Performance

- **NFR-PF-01:** Under normal classroom-sized data, opening a chapter's question-management view should complete within two seconds on the target laboratory computers.
- **NFR-PF-02:** Saving a valid question or question-order change should complete within two seconds on the target laboratory computers.

### 8.4 Maintainability and Testability

- **NFR-MT-01:** Validation rules for each exercise type shall be independently testable without manual interaction with the user interface.
- **NFR-MT-02:** Changes to one exercise type's authoring rules shall not require changes to unrelated exercise types.
- **NFR-MT-03:** Question ordering and dependent-data deletion rules shall be independently testable.
- **NFR-MT-04:** Tests shall be able to supply controlled chapter and glossary data without requiring the complete persistent data store.

## 9. Use-Case Catalogue

| ID | Use case | Primary actor | Summary |
|---|---|---|---|
| UC-05 | Manage multiple-choice questions | Administrator | Maintain prompts, options, and correct choices. |
| UC-06 | Manage vocabulary-matching questions | Administrator | Maintain prompts and correct vocabulary pairs. |
| UC-07 | Manage sentence-completion questions | Administrator | Maintain incomplete sentences and accepted completions. |
| UC-08 | Manage translation questions | Administrator | Maintain source text, model translations, and accepted alternatives. |

## 10. Detailed Use Cases

### UC-05: Manage Multiple-Choice Questions

**Primary actor:** Administrator  
**Precondition:** The selected chapter exists.  
**Trigger:** The administrator selects multiple choice as a chapter exercise type.

**Main flow:**

1. The system displays the existing multiple-choice questions for the chapter.
2. The administrator chooses to add, view, edit, delete, or reorder a question.
3. For addition or editing, the administrator enters a prompt and at least two distinct options.
4. The administrator selects exactly one correct option.
5. The system validates and saves the question and its option order.

**Alternative flows:**

- If the prompt, options, or correct selection are invalid, the system explains the problem and does not save the invalid question.
- Before deletion, the system identifies the options that will also be removed and requests confirmation.
- If deletion is not confirmed, the system leaves the question unchanged.

**Postcondition:** The chapter's multiple-choice question collection reflects the confirmed operation.

### UC-06: Manage Vocabulary-Matching Questions

**Primary actor:** Administrator  
**Precondition:** The selected chapter exists.  
**Trigger:** The administrator selects vocabulary matching as a chapter exercise type.

**Main flow:**

1. The system displays the existing vocabulary-matching questions for the chapter.
2. The administrator chooses to add, view, edit, delete, or reorder a question.
3. The administrator enters a prompt and at least two correct pairs.
4. The administrator may use terms from the chapter glossary when preparing the pairs.
5. The system validates and saves the question and its pair order.

**Alternative flows:**

- If the prompt is blank or a pair is incomplete, duplicated, or conflicting, the system explains the problem and does not save the invalid question.
- Before deletion, the system identifies the pairs that will also be removed and requests confirmation.
- If deletion is not confirmed, the system leaves the question unchanged.

**Postcondition:** The chapter's vocabulary-matching question collection reflects the confirmed operation.

### UC-07: Manage Sentence-Completion Questions

**Primary actor:** Administrator  
**Precondition:** The selected chapter exists.  
**Trigger:** The administrator selects sentence completion as a chapter exercise type.

**Main flow:**

1. The system displays the existing sentence-completion questions for the chapter.
2. The administrator chooses to add, view, edit, delete, or reorder a question.
3. The administrator enters an incomplete sentence with a clearly identified missing-text position.
4. The administrator enters a required model completion.
5. The administrator may add and order alternative accepted completions.
6. The system validates and saves the question and its accepted answers.

**Alternative flows:**

- If the sentence, missing-text position, or model completion is invalid, the system explains the problem and does not save the invalid question.
- If an accepted completion is blank or duplicated, the system explains the problem and does not save that alternative.
- Before deletion, the system identifies the accepted answers that will also be removed and requests confirmation.

**Postcondition:** The chapter's sentence-completion question collection reflects the confirmed operation.

### UC-08: Manage Translation Questions

**Primary actor:** Administrator  
**Precondition:** The selected chapter exists.  
**Trigger:** The administrator selects translation as a chapter exercise type.

**Main flow:**

1. The system displays the existing translation questions for the chapter.
2. The administrator chooses to add, view, edit, delete, or reorder a question.
3. The administrator enters the source text and a required model translation.
4. The administrator may add and order alternative accepted translations.
5. The system validates and saves the question and its accepted translations.

**Alternative flows:**

- If the source text or model translation is blank, the system explains the problem and does not save the invalid question.
- If an accepted translation is blank or duplicated, the system explains the problem and does not save that alternative.
- Before deletion, the system identifies the accepted translations that will also be removed and requests confirmation.

**Postcondition:** The chapter's translation question collection reflects the confirmed operation.

## 11. Use-Case Dependencies

```text
Existing Iteration 1 chapters
  +-- UC-05 Manage multiple-choice questions
  +-- UC-06 Manage vocabulary-matching questions
  +-- UC-07 Manage sentence-completion questions
  +-- UC-08 Manage translation questions

Existing Iteration 1 chapter glossaries
  +-- Optional vocabulary source for UC-06
```

All four use cases depend on an existing chapter. UC-06 may additionally use the chapter's existing glossary. Where team members work concurrently, they shall agree on shared question data and operation contracts before implementing their assigned exercise types.

## 12. Iteration 2 Plan

**Goal:** Enable the administrator to configure and maintain four chapter exercise types.

| Order | Team member | Use case | Deliverable |
|---:|---|---|---|
| 1 | Member 1 | UC-05: Manage multiple-choice questions | Persistent prompts, options, correct choices, and question order. |
| 2 | Member 2 | UC-06: Manage vocabulary-matching questions | Persistent prompts, correct pairs, and pair order. |
| 3 | Member 3 | UC-07: Manage sentence-completion questions | Persistent incomplete sentences, model completions, and accepted alternatives. |
| 4 | Member 4 | UC-08: Manage translation questions | Persistent source text, model translations, and accepted alternatives. |

Each member is assigned exactly one use case.

## 13. Unit-Testing Responsibilities

Each team member is responsible for implementing and maintaining the unit tests for the use case assigned to that member.

- Unit tests shall be written using JUnit 5.
- Every assigned use case shall be delivered together with its unit tests.
- Tests shall cover the normal flow, important alternative flows, validation failures, and relevant boundary cases.
- Common question tests shall cover missing chapters, type association, creation, retrieval, editing, ordering, deletion confirmation, cancelled deletion, and dependent-data deletion.
- Multiple-choice tests shall cover blank prompts, fewer than two options, blank or duplicate options, no correct option, multiple correct options, valid editing, and preservation of the correct selection.
- Vocabulary-matching tests shall cover blank prompts, fewer than two pairs, incomplete pairs, duplicate or conflicting pairs, pair ordering, and optional glossary-derived data.
- Sentence-completion tests shall cover blank sentences, missing blank markers, missing model completions, blank or duplicate alternatives, accepted-answer ordering, and editing.
- Translation tests shall cover missing source text, missing model translations, blank or duplicate alternatives, accepted-translation ordering, Persian and Urdu text preservation, and editing.
- Unit tests shall be repeatable and shall not depend on test execution order or manually prepared application state.
- When the unit under test depends on another component, the student may isolate it using a small custom stub written specifically for the test.
- Mocking frameworks, including Mockito, shall not be used.
- Custom stubs shall provide only the behaviour needed by the tests and shall not duplicate the production implementation.
- All assigned tests shall pass before the iteration is considered complete.

## 14. Acceptance Criteria

Iteration 2 shall be accepted when all of the following are demonstrated:

1. An administrator can select any subset of the four supported exercise types for an existing chapter.
2. An administrator can create, view, edit, delete, and reorder questions without modifying the chapter's instructional content or glossary.
3. Multiple-choice questions require at least two distinct options and exactly one correct option.
4. Vocabulary-matching questions require at least two complete, unambiguous correct pairs.
5. Sentence-completion questions require a marked missing-text position and a model completion and may contain distinct accepted alternatives.
6. Translation questions require source text and a model translation and may contain distinct accepted alternatives.
7. Invalid or incomplete questions are rejected without replacing previously saved valid data.
8. Confirmed question deletion removes its dependent options, pairs, and accepted alternatives without leaving orphaned data.
9. Persian and Urdu question content is preserved and displayed correctly in a readable right-to-left form.
10. Saved exercise configurations and questions remain available after the application restarts.
11. Each of the four use cases is accompanied by passing JUnit 5 unit tests owned by its assigned team member.
12. Tests that require isolated collaborators use custom stubs and do not use Mockito or another mocking framework.
13. The complete Iteration 1 and Iteration 2 unit-test suite passes.

## 15. Assumptions

- Iteration 1 has produced valid, persistent chapters, chapter structures, instructional content, and glossaries.
- The administrator is responsible for the correctness and educational suitability of all questions and answers.
- All questions belong to exactly one chapter and one exercise type.
- The application is expected to contain classroom-sized data during this iteration.

# Persian Language Learning App

## Iteration 3 Software Requirements Specification

**Version:** 1.0  
**Date:** 16 November 2026

## 1. Purpose

This document specifies the third-iteration requirements for completing the Persian Language Learning App. The iteration adds Persian-typing question authoring and enables a learner to read chapters, attempt configured exercises, receive type-specific automatic evaluation, and review results with corrective feedback.

Only functionality assigned to Iteration 3 is specified in this document.

## 2. Scope

The iteration shall support:

- Creating, viewing, editing, deleting, and reordering Persian-typing questions.
- Browsing and reading existing chapters in their administrator-configured structure.
- Viewing the Persian-to-Urdu glossary associated with a chapter.
- Attempting exercises containing any configured combination of five supported question types.
- Confirming submission and handling unanswered questions.
- Type-specific evaluation of multiple-choice, vocabulary-matching, sentence-completion, translation, and Persian-typing responses.
- Smoothed sentence-level BLEU scoring for translation responses.
- Normalized Levenshtein similarity scoring for Persian-typing responses.
- Displaying overall and per-question results with model-answer feedback.

### 2.1 Iteration 1 and 2 Prerequisites

This iteration assumes that valid chapters, component structures, instructional content, glossaries, and configured multiple-choice, vocabulary-matching, sentence-completion, and translation questions already exist.

## 3. Actors

### 3.1 Administrator

The administrator prepares Persian-typing questions and supplies their required model answers and optional accepted alternatives.

### 3.2 Learner

The learner is an Urdu-speaking person who browses and reads Persian learning chapters, consults their glossaries, attempts configured exercises, and reviews scores and corrective feedback.

Authentication and account management are outside this iteration's scope. Entry into the administrator or learner area is therefore treated as a precondition rather than a separate use case.

## 4. Key Terms

| Term | Meaning |
|---|---|
| Persian-typing question | A prompt requiring a free-text Persian response that is compared with administrator-supplied accepted answers. |
| Attempt | The collection of responses submitted for one chapter exercise. |
| Model answer | The required correct answer supplied by the administrator and displayed in corrective feedback. |
| Accepted answer | A model answer or an optional alternative used when evaluating a typed response. |
| Normalized text | Comparison text produced by consistently applying the specified Unicode, character, whitespace, diacritic, and punctuation rules. |
| BLEU | A word n-gram overlap score used here to estimate textual similarity between a submitted translation and accepted translations. |
| Levenshtein distance | The minimum number of single-character insertions, deletions, and substitutions required to transform one string into another. |
| Corrective feedback | The learner's answer, model answer, question score, and applicable correctness or similarity information. |

## 5. Functional Requirements

### 5.1 Persian-Typing Question Management

- **FR-PT-01:** The administrator shall be able to add a Persian-typing question to an existing chapter.
- **FR-PT-02:** A Persian-typing question shall contain a nonblank prompt and a required, nonblank model Persian answer.
- **FR-PT-03:** The administrator may add one or more nonblank alternative accepted Persian answers.
- **FR-PT-04:** The administrator shall be able to list and view Persian-typing questions belonging to a chapter.
- **FR-PT-05:** The administrator shall be able to edit a Persian-typing question and its accepted answers.
- **FR-PT-06:** The administrator shall be able to delete a Persian-typing question after confirming the operation.
- **FR-PT-07:** The administrator shall be able to arrange Persian-typing questions in the chapter's saved question order.
- **FR-PT-08:** The application shall prevent blank or duplicate accepted answers after normalization.
- **FR-PT-09:** Each Persian-typing question shall belong to exactly one chapter.
- **FR-PT-10:** Persian-typing question data shall remain available after the application restarts.

### 5.2 Learner Chapter Access

- **FR-LC-01:** The learner shall be able to view a list of available chapters.
- **FR-LC-02:** The learner shall be able to select and open a chapter.
- **FR-LC-03:** The application shall present the selected chapter using its administrator-configured component order.
- **FR-LC-04:** The learner shall be able to read Persian instructional content and Urdu explanations.
- **FR-LC-05:** The learner shall be able to view the glossary associated with the selected chapter.
- **FR-LC-06:** The learner shall be able to proceed from the chapter to its associated exercise.
- **FR-LC-07:** If no chapters exist, the application shall display an informative message rather than an empty or broken view.

### 5.3 Exercise Attempt and Submission

- **FR-EA-01:** The application shall present only the exercise types and questions configured for the selected chapter.
- **FR-EA-02:** The application shall present questions in their administrator-configured order.
- **FR-EA-03:** The learner shall be able to select an option for a multiple-choice question.
- **FR-EA-04:** The learner shall be able to form pairs for a vocabulary-matching question.
- **FR-EA-05:** The learner shall be able to type responses for sentence-completion, translation, and Persian-typing questions.
- **FR-EA-06:** The application shall preserve the learner's current responses while the learner moves among questions in the active attempt.
- **FR-EA-07:** The learner shall be able to submit the exercise for evaluation.
- **FR-EA-08:** The application shall request confirmation before submitting the exercise.
- **FR-EA-09:** If one or more questions are unanswered, the application shall identify them and allow the learner either to return to the exercise or submit with those questions unanswered.
- **FR-EA-10:** If the learner cancels submission, the application shall return to the active attempt without discarding responses.
- **FR-EA-11:** An unanswered question shall receive a score of zero.
- **FR-EA-12:** The application shall evaluate every submitted answer using the rule for its exercise type.
- **FR-EA-13:** The overall exercise score shall be the arithmetic mean of the individual question percentage scores.

### 5.4 Multiple-Choice Evaluation

- **FR-ME-01:** The application shall compare the learner's selected option with the administrator-identified correct option.
- **FR-ME-02:** A correct option shall receive a score of 100.
- **FR-ME-03:** An incorrect or unanswered option shall receive a score of zero.

### 5.5 Vocabulary-Matching Evaluation

- **FR-VE-01:** The application shall compare every learner-created pair with the administrator-defined correct pairs.
- **FR-VE-02:** A correctly matched pair shall contribute one correct pair to the question score.
- **FR-VE-03:** An incorrect, duplicated, or missing learner pair shall not contribute a correct pair.
- **FR-VE-04:** The question score shall equal `(number of correct pairs / total number of configured pairs) × 100`.

### 5.6 Sentence-Completion Evaluation

- **FR-CE-01:** The application shall normalize the learner response and every accepted completion before comparison.
- **FR-CE-02:** A response equal to any accepted completion after normalization shall receive a score of 100.
- **FR-CE-03:** A nonblank response that does not equal an accepted completion after normalization shall receive a score of zero.
- **FR-CE-04:** An unanswered response shall receive a score of zero.

### 5.7 Translation Evaluation

- **FR-TE-01:** The application shall normalize and tokenize the learner translation and each accepted translation.
- **FR-TE-02:** The application shall calculate a smoothed sentence-level BLEU score separately against each accepted translation.
- **FR-TE-03:** The application shall use word n-gram orders from one up to the smaller of four and the number of tokens in the learner response.
- **FR-TE-04:** Modified n-gram precision for each used order shall apply add-one smoothing as `(clippedMatchCount + 1) / (candidateNgramCount + 1)`.
- **FR-TE-05:** For each accepted translation, the brevity penalty shall be `1` when candidate length is greater than reference length and `exp(1 - referenceLength / candidateLength)` otherwise.
- **FR-TE-06:** For each accepted translation, BLEU shall equal `brevityPenalty × exp((1/N) × sum(log(smoothedPrecision_n)))`, where `N` is the highest n-gram order used.
- **FR-TE-07:** The translation question score shall be the highest BLEU score obtained against the accepted translations, multiplied by 100.
- **FR-TE-08:** An unanswered translation shall receive a score of zero without attempting BLEU division by zero.
- **FR-TE-09:** The application shall label the calculated value as a textual-similarity score rather than a definitive judgment of semantic correctness.

### 5.8 Persian-Typing Evaluation

- **FR-PE-01:** The application shall normalize the learner response and each accepted Persian answer.
- **FR-PE-02:** The application shall calculate Levenshtein distance between the response and each accepted answer.
- **FR-PE-03:** For a nonempty comparison, normalized similarity shall equal `max(0, 1 - editDistance / max(responseLength, acceptedAnswerLength))`.
- **FR-PE-04:** The Persian-typing question score shall be the highest normalized similarity obtained against the accepted answers, multiplied by 100.
- **FR-PE-05:** An exact normalized match shall receive a score of 100.
- **FR-PE-06:** An unanswered response shall receive a score of zero.
- **FR-PE-07:** The application shall label the calculated value as a character-similarity score.

### 5.9 Results and Corrective Feedback

- **FR-RF-01:** The application shall display the overall exercise score after evaluation.
- **FR-RF-02:** The application shall display the score obtained for each question.
- **FR-RF-03:** For each question, the application shall display the learner's answer and the administrator-provided model answer.
- **FR-RF-04:** For multiple-choice, vocabulary-matching, and sentence-completion questions, the application shall identify correct and incorrect responses.
- **FR-RF-05:** For translation and Persian-typing questions, the application shall display the calculated similarity score and its type.
- **FR-RF-06:** The application shall distinguish unanswered questions from answered but incorrect questions.
- **FR-RF-07:** The learner shall be able to return to the chapter after reviewing the result.
- **FR-RF-08:** Results need not remain available after the learner leaves the result view or closes the application.

## 6. Text Normalization and Score Calculation

### 6.1 Text Normalization

Before comparing a typed response with an accepted answer, the application shall consistently:

1. Apply a selected Unicode normalization form.
2. Remove optional diacritics and elongation marks that do not alter the intended base letters.
3. Convert equivalent Arabic and Persian forms of commonly confused characters to a canonical form, including Arabic **ي** to Persian **ی** and Arabic **ك** to Persian **ک** where applicable.
4. Trim leading and trailing whitespace.
5. Replace repeated internal whitespace with a single space.
6. Apply one consistent rule for ignorable punctuation to both the learner response and accepted answers.

Normalization shall not translate the response, replace words with synonyms, or silently correct spelling.

### 6.2 Question Scores

| Exercise type | Scoring rule |
|---|---|
| Multiple choice | 100 for the correct option; otherwise 0. |
| Vocabulary matching | `(correct pairs / total configured pairs) × 100`. |
| Sentence completion | 100 for a normalized exact match with any accepted completion; otherwise 0. |
| Translation | Highest smoothed sentence-level BLEU score against the accepted translations, multiplied by 100. |
| Persian typing | Highest normalized Levenshtein similarity against the accepted answers, multiplied by 100. |

All question scores shall remain within the inclusive range from 0 to 100.

### 6.3 Overall Exercise Score

All questions shall have equal weight. The overall exercise percentage shall be calculated as:

`sum of question percentage scores / total number of configured questions`

The application shall use unrounded question values in the overall calculation and apply one consistent rounding rule only when displaying scores.

## 7. Data Requirements

### 7.1 Existing Content and Question Data

This iteration shall read the following existing data without duplicating or altering it:

- Chapter identifier, title, selected components, component order, and instructional content
- Chapter glossary entries
- Multiple-choice prompts, ordered options, and correct options
- Vocabulary-matching prompts and correct pairs
- Sentence-completion prompts, model completions, and accepted alternatives
- Translation source text, model translations, and accepted alternatives

### 7.2 Persian-Typing Question

- Unique identifier
- Parent chapter identifier
- Display order
- Prompt
- Required model Persian answer
- Optional ordered alternative accepted Persian answers

### 7.3 Active Attempt

- Selected chapter identifier
- Ordered question identifiers
- Current response for each question
- Submission-confirmation state

### 7.4 Current Result

- Overall exercise score
- Question identifier and exercise type
- Learner response
- Model answer
- Question score
- Correct, incorrect, unanswered, or similarity-based status as applicable

Active-attempt and result data need not persist after the learner leaves the applicable workflow or closes the application.

## 8. Validation and Business Rules

- **BR-01:** A Persian-typing question shall not be saved without an existing parent chapter.
- **BR-02:** A Persian-typing prompt and model answer shall not be blank.
- **BR-03:** Accepted Persian answers shall not be blank or duplicated after normalization.
- **BR-04:** The application shall request confirmation before deleting a Persian-typing question or accepted alternative.
- **BR-05:** Deleting a Persian-typing question shall delete its accepted answers.
- **BR-06:** An exercise shall not begin unless its chapter contains at least one valid configured question.
- **BR-07:** The active attempt shall contain only questions belonging to the selected chapter.
- **BR-08:** A submitted question shall receive exactly one score from the evaluation rule for its exercise type.
- **BR-09:** An unanswered question shall receive zero regardless of its exercise type.
- **BR-10:** All question scores and the overall score shall remain within the inclusive range from 0 to 100.
- **BR-11:** Multiple accepted answers shall be evaluated independently, and the highest applicable score shall be retained.
- **BR-12:** Evaluation shall not modify questions, accepted answers, chapter content, or glossary data.
- **BR-13:** BLEU and Levenshtein results shall be identified as similarity scores.
- **BR-14:** Cancelling submission shall preserve all responses in the active attempt.
- **BR-15:** Results shall correspond to the exact responses confirmed for submission.
- **BR-16:** A failed evaluation shall not display a partial result as a completed result.

## 9. Non-Functional Requirements

### 9.1 Usability and Language Support

- **NFR-US-01:** Learner-facing navigation, instructions, and feedback shall be understandable to Urdu-speaking users.
- **NFR-US-02:** Persian and Urdu content shall support right-to-left display and text entry.
- **NFR-US-03:** Mixed Persian, Urdu, numbers, blank markers, scores, and punctuation shall remain readable and correctly ordered.
- **NFR-US-04:** The application shall use legible fonts capable of displaying all required Persian and Urdu characters.
- **NFR-US-05:** The current chapter, question position, unanswered-question state, and submission controls shall be clearly visible where applicable.
- **NFR-US-06:** Destructive administration actions and exercise submission shall require confirmation.
- **NFR-US-07:** Validation and evaluation errors shall clearly explain the affected operation without discarding valid entered data.

### 9.2 Reliability and Determinism

- **NFR-RL-01:** Saved Persian-typing questions and accepted answers shall remain available after the application restarts.
- **NFR-RL-02:** A failed question validation shall not create a partial or malformed record.
- **NFR-RL-03:** Repeating an evaluation with the same normalized responses, accepted answers, and configured questions shall produce the same question and overall scores.
- **NFR-RL-04:** Moving among questions shall not discard responses in the active attempt.
- **NFR-RL-05:** Evaluation failure shall leave stored chapter and question data unchanged.

### 9.3 Performance

- **NFR-PF-01:** Under normal classroom-sized data, opening a chapter or exercise should complete within two seconds on the target laboratory computers.
- **NFR-PF-02:** Evaluation and result generation should complete within two seconds for an exercise containing up to 100 questions.

### 9.4 Maintainability and Testability

- **NFR-MT-01:** The evaluation rule for each exercise type shall be independently testable without manual interaction with the user interface.
- **NFR-MT-02:** Text normalization, BLEU calculation, Levenshtein distance, normalized similarity, and overall-score calculation shall be independently testable.
- **NFR-MT-03:** Submission confirmation, unanswered-question handling, and active-response preservation shall be independently testable.
- **NFR-MT-04:** Result presentation data shall be testable independently from the visual interface.
- **NFR-MT-05:** Tests shall be able to supply controlled chapters, questions, and answers without requiring the complete persistent data store.

## 10. Use-Case Catalogue

| ID | Use case | Primary actor | Summary |
|---|---|---|---|
| UC-09 | Manage Persian-typing questions | Administrator | Maintain prompts, model Persian answers, and accepted alternatives. |
| UC-10 | Browse, select, and read a chapter | Learner | Choose a chapter, read its configured content, and consult its glossary. |
| UC-11 | Attempt a chapter exercise | Learner | Answer and submit the question types configured for a chapter. |
| UC-12 | View results and corrective feedback | Learner | Review the overall score, question scores, answers, and model-answer feedback. |

## 11. Detailed Use Cases

### UC-09: Manage Persian-Typing Questions

**Primary actor:** Administrator  
**Precondition:** The selected chapter exists.  
**Trigger:** The administrator selects Persian typing as a chapter exercise type.

**Main flow:**

1. The system displays the existing Persian-typing questions for the chapter.
2. The administrator chooses to add, view, edit, delete, or reorder a question.
3. The administrator enters a prompt and a required model Persian answer.
4. The administrator may add and order alternative accepted Persian answers.
5. The system normalizes answers for duplicate detection, validates the question, and saves it.

**Alternative flows:**

- If the prompt or model answer is blank, the system explains the problem and does not save the invalid question.
- If an accepted answer is blank or duplicates another after normalization, the system explains the problem and does not save that alternative.
- Before deletion, the system identifies the accepted answers that will also be removed and requests confirmation.

**Postcondition:** The chapter's Persian-typing question collection reflects the confirmed operation.

### UC-10: Browse, Select, and Read a Chapter

**Primary actor:** Learner  
**Precondition:** At least one valid chapter exists.  
**Trigger:** The learner opens the chapter list.

**Main flow:**

1. The system displays the available chapters.
2. The learner selects a chapter.
3. The system displays the chapter components in their administrator-defined order.
4. The learner reads the Persian instructional content and Urdu explanations.
5. The learner may view the associated glossary.
6. The learner may proceed to the chapter exercise or return to the chapter list.

**Alternative flow:** If no chapters exist, the system displays an informative message instead of an empty or broken view.

**Postcondition:** The selected chapter remains available for reading or exercise selection.

### UC-11: Attempt a Chapter Exercise

**Primary actor:** Learner  
**Preconditions:** The learner has selected a chapter, and the chapter has at least one valid configured question.  
**Trigger:** The learner chooses to attempt the chapter exercise.

**Main flow:**

1. The system presents the configured questions in their saved order.
2. The learner selects, matches, or types responses as required by each question.
3. The learner may move among questions without losing current responses.
4. The learner chooses to submit the exercise.
5. The system asks for confirmation and identifies unanswered questions, if any.
6. The learner confirms submission.
7. The system evaluates every response using the rule for its exercise type.
8. The system calculates the overall exercise score.
9. The system makes the completed result available to UC-12.

**Alternative flows:**

- The learner cancels submission and returns to the exercise with all responses preserved.
- The learner confirms submission with unanswered questions; each unanswered question receives zero.
- If evaluation fails, the system displays an error and does not present a partial result as complete.

**Postcondition:** A complete result for the confirmed current attempt has been calculated.

### UC-12: View Results and Corrective Feedback

**Primary actor:** Learner  
**Precondition:** The system has successfully evaluated the current attempt.  
**Trigger:** Evaluation completes.

**Main flow:**

1. The system displays the overall exercise score.
2. The system displays each question, the learner's answer, the model answer, and the question score.
3. The system identifies correct, incorrect, and unanswered objective responses.
4. The system labels translation and Persian-typing scores as similarity-based and identifies the similarity type.
5. The learner reviews the corrective feedback.
6. The learner returns to the chapter or chapter list.

**Postcondition:** The learner has been shown the outcome of the current attempt.

## 12. Use-Case Dependencies

```text
Existing Iteration 1 chapters, content, and glossaries
  +-- UC-10 Browse, select, and read a chapter

Existing Iteration 2 exercise questions
  +-- UC-11 Attempt a chapter exercise

Existing chapters
  +-- UC-09 Manage Persian-typing questions
        +-- UC-11 Attempt a chapter exercise

UC-10 Browse and read a chapter
  +-- UC-11 Attempt a chapter exercise
        +-- UC-12 View results and corrective feedback
```

UC-09 completes question authoring. UC-10 exposes the existing chapter content to the learner. UC-11 depends on a selected chapter and its configured questions. UC-12 depends on a successfully evaluated attempt. Where team members work concurrently, they shall agree on shared question, response, evaluation, and result contracts before implementing dependent behaviour.

## 13. Iteration 3 Plan

**Goal:** Complete question authoring and deliver the end-to-end learner reading, exercise, evaluation, and feedback workflow.

| Order | Team member | Use case | Deliverable |
|---:|---|---|---|
| 1 | Member 4 | UC-09: Manage Persian-typing questions | Persistent prompts, model answers, accepted alternatives, and question order. |
| 2 | Member 3 | UC-10: Browse, select, and read a chapter | Chapter list, configured reading view, and glossary access. |
| 3 | Member 2 | UC-11: Attempt a chapter exercise | Response entry, submission handling, and evaluation for all five question types. |
| 4 | Member 1 | UC-12: View results and corrective feedback | Overall and per-question scores with model-answer feedback. |

Each member is assigned exactly one use case.

## 14. Unit-Testing Responsibilities

Each team member is responsible for implementing and maintaining the unit tests for the use case assigned to that member.

- Unit tests shall be written using JUnit 5.
- Every assigned use case shall be delivered together with its unit tests.
- Tests shall cover the normal flow, important alternative flows, validation failures, and relevant boundary cases.
- Persian-typing authoring tests shall cover required prompts, required model answers, blank or normalized-duplicate alternatives, ordering, editing, deletion confirmation, and persistence.
- Chapter-access tests shall cover no chapters, configured component order, Persian and Urdu text preservation, glossary access, and chapter-to-exercise navigation.
- Attempt tests shall cover all five response forms, question order, movement among questions, response preservation, submission confirmation, cancelled submission, unanswered-question warnings, confirmed unanswered questions, and evaluation failure.
- Normalization tests shall cover Unicode normalization, diacritics, elongation marks, equivalent Arabic and Persian character forms, whitespace, and punctuation.
- Multiple-choice, matching, and sentence-completion tests shall cover correct, incorrect, partially correct where applicable, and unanswered responses.
- BLEU tests shall cover tokenization, n-gram orders one through four, clipped counts, add-one smoothing, brevity penalty, short responses, multiple accepted translations, empty responses, deterministic scores, and numeric boundaries.
- Levenshtein tests shall cover insertions, deletions, substitutions, exact matches, normalized text, multiple accepted answers, empty responses, deterministic scores, and numeric boundaries.
- Overall-score tests shall cover equal weighting, unanswered questions, mixed exercise types, unrounded intermediate values, and display rounding.
- Result tests shall cover overall and question scores, learner and model answers, correctness states, similarity labels, and return navigation.
- Unit tests shall be repeatable and shall not depend on test execution order or manually prepared application state.
- When the unit under test depends on another component, the student may isolate it using a small custom stub written specifically for the test.
- Mocking frameworks, including Mockito, shall not be used.
- Custom stubs shall provide only the behaviour needed by the tests and shall not duplicate the production implementation.
- All tests from Iterations 1, 2, and 3 shall pass before this iteration is considered complete.

## 15. Acceptance Criteria

Iteration 3 shall be accepted when all of the following are demonstrated:

1. An administrator can create, view, edit, delete, and reorder valid Persian-typing questions and accepted answers.
2. A learner can browse and read a chapter using its configured component order and consult its glossary.
3. A learner can answer any configured combination of the five supported question types.
4. Moving among questions and cancelling submission preserves the active responses.
5. Submission requires confirmation and identifies unanswered questions before final submission.
6. Multiple-choice, matching, and sentence-completion answers are evaluated according to their specified rules.
7. Translation answers are evaluated using the specified smoothed sentence-level BLEU calculation.
8. Persian-typing answers are evaluated using normalized Levenshtein similarity.
9. Unanswered questions receive zero, and all question and overall scores remain between 0 and 100.
10. The overall score uses equal question weighting and unrounded intermediate values.
11. Results display the overall score, per-question scores, learner answers, model answers, correctness states, and similarity labels.
12. Evaluation does not modify chapter content, questions, accepted answers, or glossaries.
13. Each of the four use cases is accompanied by passing JUnit 5 unit tests owned by its assigned team member.
14. Tests that require isolated collaborators use custom stubs and do not use Mockito or another mocking framework.
15. The complete Iterations 1, 2, and 3 unit-test suite passes.

## 16. Assumptions

- Iterations 1 and 2 have produced valid, persistent chapters, component content, glossaries, and four configured exercise types.
- The administrator is responsible for the linguistic correctness and educational suitability of all Persian-typing questions and accepted answers.
- Every configured question has a valid model answer and the type-specific data required for evaluation.
- All questions have equal weight in the overall exercise score.
- BLEU and Levenshtein scores are textual-similarity measures and are not definitive judgments of semantic correctness.
- Learner identity, persistent attempt history, progress reports, and personalized recommendations are outside this iteration's scope.

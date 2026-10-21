# UC-02: Configure Chapter Structure

## Opening the editor

1. Run `com.persianlearning.AppMain` with the existing MySQL configuration.
2. Choose **Configure Chapter Structure (UC-02)** on the administrator dashboard.
3. In the chapter-selection dialog, choose an existing chapter from the combobox,
   then choose **Open**. **Cancel** closes the dialog without opening a chapter.
4. Add, remove or reorder component types, then choose **Save Structure**.
5. Close and reopen the chapter's editor to view its saved structure.

**Manage Chapters (UC-01)** retains Create, Rename, Delete and Refresh. Its screen
does not contain structure-editing controls. UC-02 owns its small selection dialog
inside `ChapterStructureView`, without chapter CRUD controls or a separate
selection view/controller. Its chapter lookup goes through
`ChapterStructureController`, `ChapterStructureBO` and the existing DAL facade.

The UC-02 dialog reloads chapters whenever it is opened from the dashboard.
Loading runs in a background worker; repeated clicks do not start duplicate
requests. Closing and reopening the dialog obtains the latest saved chapters.
An empty list directs the administrator to create a chapter through UC-01.
The selection uses the chapter ID, so identical titles do not open the wrong
chapter. The editor heading uses the loaded title; unsaved UC-01 text is separate.

The dialog reuses `IDALFacade.getAllChapters()`. Its MySQL DAO currently
logs SQL failures and returns an empty list, so check the application logs if
chapters unexpectedly disappear; changing that shared DAO contract is separate
from this navigation change. Exceptions propagated by the lookup show a retry
message; reopening UC-02 from the dashboard retries the lookup.

## Behavior

- Each component type can appear once. Glossary is required and can be reordered.
- Opening an unconfigured chapter preselects Glossary without writing to MySQL.
- Retained components keep their IDs and content; new components receive UUIDs
  and blank content. Orders are stored from zero and displayed from one.
- Removing an optional component removes its row and instructional content when
  saved. The editor asks for confirmation when it has loaded nonblank content.
- Cancel and Reload ask before discarding edits. A declined confirmation preserves
  the draft. Failed loads and saves do not silently replace it with an empty list.
- Cancelling chapter selection preserves the editor's current draft and status.
  Selecting another chapter asks before discarding unsaved structure edits;
  selecting the current chapter preserves its draft and updates its saved title.
- MySQL saves are transactional. Temporary order indexes avoid unique-key
  conflicts, and retained-row updates do not overwrite instructional content.
- Structure changes leave `glossary_entry` records and other chapters alone.
- Database work initiated by the structure editor runs in background workers;
  its Swing model updates run on the event thread.
- A successful save followed by a failed refresh is reported as saved, with an
  instruction to reopen or reload the chapter.

## Contracts for teammates

- `AdminView.setStructureView(view)` connects the existing structure view to the
  dashboard. `AppMain` supplies that view and its existing controller.
- `ChapterStructureView.openChapterSelection()` starts chapter lookup, displays
  the combobox dialog and opens the selected chapter. Call it on the Swing event
  thread; the view performs database lookup in a background worker.
- `ChapterStructureController.getAvailableChapters()` delegates to
  `ChapterStructureBO.getAvailableChapters()`, which reads through
  `IDALFacade.getAllChapters()`. Neither method writes chapter data.
- `ChapterStructureView.openForChapter(id, title)` opens an existing chapter.
- `ChapterStructureBO.getSupportedComponents()` returns the seven supported types.
- `getStructure(id)` loads ordered components and propagates data-access failures.
- `configureStructure(id, types)` validates and merges the requested structure,
  returning a `ValidationResult`.
- `IDALFacade.saveStructure(id, components)` delegates to transactional MySQL
  saving. Candidate component orders must match their zero-based list positions.
- `getComponentsByChapterId(id)` returns ordered persisted components. An empty
  result means no components; a database failure throws `DataAccessException`.

UC-03 can use the stable component IDs and existing content fields. Its
`getComponentById` and `updateComponentContent` MySQL methods are still scaffolds
for the content owner to implement; configuring structure does not implement
instructional-content editing.

The standalone `deleteComponent` and `deleteComponentsByChapterId` methods are
also scaffolds. UC-02 removes omitted components inside its own transaction;
UC-01 chapter deletion uses the schema's foreign-key cascades, verified by tests.

UC-04 stores glossary entries by chapter ID in `glossary_entry`. Its records are
separate from the Glossary component that determines the chapter's structure.

The completed runtime flow uses MySQL. MongoDB DAO implementations remain
scaffolded and require separate implementation and verification.

## Class diagram alignment

The chapter-selection refactor adds three public operations to existing classes:

1. `ChapterStructureBO.getAvailableChapters(): List<Chapter>`
2. `ChapterStructureController.getAvailableChapters(): List<Chapter>`
3. `ChapterStructureView.openChapterSelection(): void`

The extra selection view and controller have been removed. No separate public
`displayChapterSelection(...)` operation is needed. The shared class-diagram file
has not been edited; teammates should include these operations, along with the
existing `loadStructure(...)` and `openForChapter(...)` operations, when updating
the diagram to match the implementation.

## Verification

At this handoff, all 197 tests across 15 test classes passed: 171 unit/controller/
Swing tests and 26 tests using MySQL. Production and test sources compiled with
Java 8 compatibility. Tests ran through the locally available JUnit runner after
Maven compilation; the Maven test goal was not used for this verification.

The test suite covers validation, BO merging, controller/view calls, Swing draft
editing, transaction rollback, concurrent reading, chapter isolation, dashboard
navigation through the chapter-selection dialog, background selection loading,
fresh chapter lookup and retry, duplicate-title selection by ID, draft preservation
on dialog cancellation, chapter switching, saving/reopening and UC-01 CRUD with
child-record cascade deletion.
Integration tests use UUID-scoped fixtures and remove their own records.

Maven tests require the configured MySQL schema and resolved test dependencies.
Surefire sets `java.awt.headless=true` so automated Swing tests do not open native
windows. For direct IDE JUnit runs, use the same VM argument. Native confirmation
dialogs are represented by controlled test-view responses in automated tests.

Manual desktop check: run AppMain, open UC-02, select a chapter, change its order,
save, close and reopen. Also verify Cancel, both confirmation choices, and the
chapter-management actions. Keep `config.properties` and database credentials
out of commits.

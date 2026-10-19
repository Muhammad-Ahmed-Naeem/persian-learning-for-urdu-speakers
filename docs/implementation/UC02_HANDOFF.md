# UC-02: Configure Chapter Structure

## Opening the editor

1. Run `com.persianlearning.AppMain` with the existing MySQL configuration.
2. Choose **Configure Chapter Structure (UC-02)** on the administrator dashboard.
3. Select a chapter in the chapter list, then choose **Configure Structure**.
4. Add, remove or reorder component types, then choose **Save Structure**.
5. Close and reopen the chapter's editor to view its saved structure.

The chapter-management screen also provides **Configure Structure** directly.
The selection uses the chapter ID, so identical chapter titles do not cause the
wrong chapter to open. The editor heading uses the saved chapter title, not an
unsaved value in the rename field. Use **Refresh** to update the chapter list.

## Behavior

- Each component type can appear once. Glossary is required and can be reordered.
- Opening an unconfigured chapter preselects Glossary without writing to MySQL.
- Retained components keep their IDs and content; new components receive UUIDs
  and blank content. Orders are stored from zero and displayed from one.
- Removing an optional component removes its row and instructional content when
  saved. The editor asks for confirmation when it has loaded nonblank content.
- Cancel and Reload ask before discarding edits. A declined confirmation preserves
  the draft. Failed loads and saves do not silently replace it with an empty list.
- MySQL saves are transactional. Temporary order indexes avoid unique-key
  conflicts, and retained-row updates do not overwrite instructional content.
- Structure changes leave `glossary_entry` records and other chapters alone.
- Database work initiated by the structure editor runs in background workers;
  its Swing model updates run on the event thread.
- A successful save followed by a failed refresh is reported as saved, with an
  instruction to reopen or reload the chapter.

## Contracts for teammates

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

## Verification

At this handoff, all 166 tests across 14 test classes passed: 142 unit/controller/
Swing tests and 24 tests using MySQL. Production and test sources compiled with
Java 8 compatibility. Tests ran through the locally available JUnit runner after
Maven compilation; the Maven test goal was not used for this verification.

The test suite covers validation, BO merging, controller/view calls, Swing draft
editing, transaction rollback, concurrent reading, chapter isolation, dashboard
navigation, saving/reopening and UC-01 CRUD with child-record cascade deletion.
Integration tests use UUID-scoped fixtures and remove their own records.

Maven tests require the configured MySQL schema and resolved test dependencies.
Surefire sets `java.awt.headless=true` so automated Swing tests do not open native
windows. For direct IDE JUnit runs, use the same VM argument. Native confirmation
dialogs are represented by controlled test-view responses in automated tests.

Manual desktop check: run AppMain, open UC-02, select a chapter, change its order,
save, close and reopen. Also verify Cancel, both confirmation choices, and the
chapter-management actions. Keep `config.properties` and database credentials
out of commits.

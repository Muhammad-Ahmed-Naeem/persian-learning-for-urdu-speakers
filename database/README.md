# Database

This folder contains the relational MySQL schema and seed data for the Persian Learning App (Iteration 1).

## Schema Overview

The database strictly reflects our **Chen notation EER diagram** and **UML class diagrams**:

| Table | Entity Type | Purpose | Key Constraints |
|---|---|---|---|
| `component_type` | Lookup table | Supported instructional components (FR-CS-01) | Primary key on `type_name` |
| `chapter` | Strong entity | Core chapter records (UC-01) | Primary key on `chapter_id`, non-blank `title` |
| `chapter_component` | Weak entity | Configurable chapter sections (UC-02, UC-03) | `UNIQUE(chapter_id, component_type)`, `UNIQUE(chapter_id, order_index)`, `ON DELETE CASCADE` |
| `glossary_entry` | Strong entity | Persian-to-Urdu vocabulary (UC-04) | Total participation with `chapter`, `ON DELETE CASCADE` |

*Note: `is_complete` is modeled as a derived attribute in the EER diagram, computed dynamically at runtime (`ChapterContentBO.isChapterComplete()`).*

## Setup Instructions

### Option 1: Via MySQL Command Line
Run this from the project root:
```bash
mysql -u root -p < database/schema.sql
```

### Option 2: Via MySQL Workbench
1. Open MySQL Workbench and connect to your local MySQL 8.0 server.
2. Go to **File** ➔ **Open SQL Script...** and select `database/schema.sql`.
3. Click the yellow lightning bolt icon (⚡) to execute the whole script.

### Option 3: Update Local Configuration
Once executed:
1. Make a copy of `src/main/resources/config.properties.example` and name it `config.properties`.
2. Set your MySQL `db.username` and `db.password`.

## Optional demo lessons

After setting up the schema, run [demo-lessons.sql](demo-lessons.sql) to add five beginner lessons for Urdu speakers. Each has a Persian dialogue and reading, Urdu explanations and examples, seven glossary entries, and six questions covering all five exercise types.

From the project root in Command Prompt, substitute your MySQL username if needed.

```cmd
mysql --default-character-set=utf8mb4 -u root -p < database\demo-lessons.sql
```

Use the normal stop-on-error behavior for the import. The script adds the curriculum in a transaction and skips a demo lesson if its ID or title is already present. If a custom glossary already uses one of the demo terms, the schema's global glossary uniqueness rule rejects the import and the transaction rolls back when the client exits.

Refresh the chapter library to find the lessons numbered **۰۱** through **۰۵**.


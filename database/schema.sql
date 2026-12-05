-- Database Schema for Persian Language Learning App (Iteration 1)
-- Target DBMS : MySQL 8.0+
-- Encoding    : UTF-8 (utf8mb4 / utf8mb4_unicode_ci)


-- 1. Create and select Database
CREATE DATABASE IF NOT EXISTS persian_learning
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE persian_learning;


-- Table: component_type (Lookup table for supported chapter components)
CREATE TABLE IF NOT EXISTS component_type (
    type_name       VARCHAR(50)  NOT NULL,
    display_name    VARCHAR(100) NOT NULL,
    description     VARCHAR(255) NULL,
    PRIMARY KEY (type_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- supported component types
INSERT INTO component_type (type_name, display_name, description) VALUES
('LEARNING_OBJECTIVES', 'Learning Objectives', 'Stated goals and learning outcomes for the chapter'),
('PERSIAN_DIALOGUE',    'Persian Dialogue',    'Conversational Persian exchange between speakers'),
('PERSIAN_READING',     'Persian Reading',     'Persian reading passage or text'),
('URDU_EXPLANATION',   'Urdu Explanation',    'Instructional Urdu explanation or translation'),
('GRAMMAR_NOTE',        'Grammar Note',        'Specific Persian grammar rules and linguistic notes'),
('EXAMPLES',            'Examples',            'Illustrative Persian sentences with Urdu equivalents'),
('GLOSSARY',            'Glossary',            'Persian-to-Urdu vocabulary introduced in this chapter')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name);


-- Table: chapter
-- UC-01: Manage Chapters and Basic Details
CREATE TABLE IF NOT EXISTS chapter (
    chapter_id      VARCHAR(36)  NOT NULL,
    title           VARCHAR(255) NOT NULL,
    version         INT          NOT NULL DEFAULT 1,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Note: 'is_complete' is a derived attribute (EER diagram) which will be evaluated at runtime



-- Table: chapter_component (Weak entity set belonging to Chapter)
-- UC-02: Configure Chapter Structure & UC-03: Manage Instructional Content
CREATE TABLE IF NOT EXISTS chapter_component (
    component_id    VARCHAR(36)  NOT NULL,
    chapter_id      VARCHAR(36)  NOT NULL,
    component_type  VARCHAR(50)  NOT NULL,
    order_index     INT          NOT NULL,
    content         MEDIUMTEXT   NOT NULL DEFAULT (''),
    version         INT          NOT NULL DEFAULT 1,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (component_id),
    
    -- EER Constraint: Weak entity identified by chapter + component_type
    -- (A chapter has at most one component of each type)
    CONSTRAINT uq_chapter_component UNIQUE (chapter_id, component_type),
    
    -- EER Constraint: order_index is unique within each chapter
    CONSTRAINT uq_chapter_order UNIQUE (chapter_id, order_index),
    
    -- Cascade delete components when chapter is deleted 
    CONSTRAINT fk_component_chapter
        FOREIGN KEY (chapter_id) REFERENCES chapter (chapter_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
        
    CONSTRAINT fk_component_type
        FOREIGN KEY (component_type) REFERENCES component_type (type_name)
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Table: glossary_entry 
-- UC-04: Manage Chapter Glossary
CREATE TABLE IF NOT EXISTS glossary_entry (
    entry_id        VARCHAR(36)  NOT NULL,
    chapter_id      VARCHAR(36)  NOT NULL,
    persian_word    VARCHAR(255) NOT NULL,
    urdu_meaning    TEXT         NOT NULL,
    version         INT          NOT NULL DEFAULT 1,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (entry_id),
    
    -- Cascade delete glossary entries when chapter is deleted 
    CONSTRAINT fk_glossary_chapter
        FOREIGN KEY (chapter_id) REFERENCES chapter (chapter_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
        
    -- a Persian word may appear in at most one chapter's glossary (enforced globally).
    -- Under utf8mb4_unicode_ci, words that differ only in diacritics may be treated as equal
    -- (e.g. كتاب vs کتاب — Arabic kaf vs Persian kaf). The GlossaryBO layer does an exact-string
    -- check first; this constraint is a safety net at the database level.
    CONSTRAINT uq_glossary_persian UNIQUE (persian_word),
    INDEX idx_glossary_chapter (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Iteration 2: Chapter Exercise Authoring (UC-05, UC-06, UC-07, UC-08)

-- Lookup table for supported exercise types
CREATE TABLE IF NOT EXISTS exercise_type (
    type_name       VARCHAR(50)  NOT NULL,
    display_name    VARCHAR(100) NOT NULL,
    description     VARCHAR(255) NULL,
    PRIMARY KEY (type_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO exercise_type (type_name, display_name, description) VALUES
('MULTIPLE_CHOICE',     'Multiple Choice',       'Multiple-choice questions with single correct choice'),
('VOCABULARY_MATCHING', 'Vocabulary Matching',   'Match Persian words with corresponding Urdu meanings'),
('SENTENCE_COMPLETION', 'Sentence Completion',   'Fill in the blank with correct model or accepted answer'),
('TRANSLATION',         'Translation',           'Translate sentence between Persian and Urdu with accepted alternatives'),
('PERSIAN_TYPING',      'Persian Typing',        'Type Persian sentence accurately with accepted alternative spellings')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name);


-- Chapter exercise configuration (which exercise types are active for a chapter)
CREATE TABLE IF NOT EXISTS chapter_exercise_config (
    chapter_id      VARCHAR(36) NOT NULL,
    exercise_type   VARCHAR(50) NOT NULL,
    created_at      TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (chapter_id, exercise_type),
    CONSTRAINT fk_cec_chapter FOREIGN KEY (chapter_id) REFERENCES chapter (chapter_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_cec_type FOREIGN KEY (exercise_type) REFERENCES exercise_type (type_name) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Base question table (Option B - Single table inheritance for Question supertype)
CREATE TABLE IF NOT EXISTS question (
    question_id         VARCHAR(36)  NOT NULL,
    chapter_id          VARCHAR(36)  NOT NULL,
    exercise_type       VARCHAR(50)  NOT NULL,
    prompt              TEXT         NOT NULL,
    display_order       INT          NOT NULL,
    incomplete_sentence TEXT         NULL,
    model_answer        TEXT         NULL,
    source_text         TEXT         NULL,
    version             INT          NOT NULL DEFAULT 1,
    created_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (question_id),
    CONSTRAINT uq_question_order UNIQUE (chapter_id, display_order),
    CONSTRAINT fk_question_chapter FOREIGN KEY (chapter_id) REFERENCES chapter (chapter_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_question_type FOREIGN KEY (exercise_type) REFERENCES exercise_type (type_name) ON UPDATE CASCADE,
    INDEX idx_question_chapter (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- UC-05: Multiple Choice Options
CREATE TABLE IF NOT EXISTS mcq_option (
    option_id       VARCHAR(36)  NOT NULL,
    question_id     VARCHAR(36)  NOT NULL,
    option_text     TEXT         NOT NULL,
    is_correct      BOOLEAN      NOT NULL DEFAULT FALSE,
    order_index     INT          NOT NULL,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (option_id),
    CONSTRAINT uq_mcq_order UNIQUE (question_id, order_index),
    CONSTRAINT fk_mcq_question FOREIGN KEY (question_id) REFERENCES question (question_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_mcq_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- UC-06: Vocabulary Matching Pairs
CREATE TABLE IF NOT EXISTS matching_pair (
    pair_id             VARCHAR(36)  NOT NULL,
    question_id         VARCHAR(36)  NOT NULL,
    left_item           VARCHAR(255) NOT NULL,
    right_item          VARCHAR(255) NOT NULL,
    order_index         INT          NOT NULL,
    glossary_entry_id   VARCHAR(36)  NULL,
    created_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pair_id),
    CONSTRAINT uq_pair_order UNIQUE (question_id, order_index),
    CONSTRAINT fk_pair_question FOREIGN KEY (question_id) REFERENCES question (question_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_pair_glossary FOREIGN KEY (glossary_entry_id) REFERENCES glossary_entry (entry_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_pair_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- UC-07: Sentence Completion Alternatives
CREATE TABLE IF NOT EXISTS alternative_completion (
    alt_id              VARCHAR(36)  NOT NULL,
    question_id         VARCHAR(36)  NOT NULL,
    alternative_text    VARCHAR(255) NOT NULL,
    order_index         INT          NOT NULL,
    created_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (alt_id),
    CONSTRAINT uq_alt_completion_text UNIQUE (question_id, alternative_text),
    CONSTRAINT uq_alt_completion_order UNIQUE (question_id, order_index),
    CONSTRAINT fk_alt_completion_q FOREIGN KEY (question_id) REFERENCES question (question_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_alt_comp_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- UC-08: Translation Alternatives
CREATE TABLE IF NOT EXISTS alternative_translation (
    alt_id              VARCHAR(36)  NOT NULL,
    question_id         VARCHAR(36)  NOT NULL,
    alternative_text    TEXT         NOT NULL,
    order_index         INT          NOT NULL,
    created_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (alt_id),
    CONSTRAINT uq_alt_trans_order UNIQUE (question_id, order_index),
    CONSTRAINT fk_alt_trans_q FOREIGN KEY (question_id) REFERENCES question (question_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_alt_trans_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Iteration 3: UC-09 Persian-Typing Alternatives
CREATE TABLE IF NOT EXISTS alternative_persian_typing (
    alt_id              VARCHAR(36)  NOT NULL,
    question_id         VARCHAR(36)  NOT NULL,
    alternative_text    TEXT         NOT NULL,
    order_index         INT          NOT NULL,
    created_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (alt_id),
    CONSTRAINT uq_alt_typing_order UNIQUE (question_id, order_index),
    CONSTRAINT fk_alt_typing_q FOREIGN KEY (question_id) REFERENCES question (question_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_alt_typing_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

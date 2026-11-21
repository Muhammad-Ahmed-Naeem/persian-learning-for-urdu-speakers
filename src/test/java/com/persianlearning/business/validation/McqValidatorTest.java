package com.persianlearning.business.validation;

import com.persianlearning.model.McqOption;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests for McqValidator (UC-05)
// Written by Ahmed Naeem
public class McqValidatorTest {

    private List<McqOption> options;

    @BeforeEach
    public void setUp() {
        options = new ArrayList<>();
    }

    @AfterEach
    public void tearDown() {
        options = null;
    }

    @Test
    public void testValidMcqReturnsOk() {
        options.add(new McqOption("o1", "q1", "Tehran", true, 1));
        options.add(new McqOption("o2", "q1", "Isfahan", false, 2));
        options.add(new McqOption("o3", "q1", "Shiraz", false, 3));
        options.add(new McqOption("o4", "q1", "Tabriz", false, 4));

        ValidationResult result = McqValidator.validate("What is the capital of Iran?", options);
        assertTrue(result.isValid());
        assertNull(result.getField());
    }

    @Test
    public void testNullPromptFails() {
        options.add(new McqOption("o1", "q1", "Option A", true, 1));
        options.add(new McqOption("o2", "q1", "Option B", false, 2));

        ValidationResult result = McqValidator.validate(null, options);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
        assertNotNull(result.getMessage());
    }

    @Test
    public void testEmptyPromptFails() {
        options.add(new McqOption("o1", "q1", "Option A", true, 1));
        options.add(new McqOption("o2", "q1", "Option B", false, 2));

        ValidationResult result = McqValidator.validate("", options);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
    }

    @Test
    public void testWhitespaceOnlyPromptFails() {
        options.add(new McqOption("o1", "q1", "Option A", true, 1));
        options.add(new McqOption("o2", "q1", "Option B", false, 2));

        ValidationResult result = McqValidator.validate("   \t\n  ", options);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
    }

    @Test
    public void testNullOptionsListFails() {
        ValidationResult result = McqValidator.validate("Sample question?", null);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
    }

    @Test
    public void testEmptyOptionsListFails() {
        ValidationResult result = McqValidator.validate("Sample question?", options);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
    }

    @Test
    public void testSingleOptionFails() {
        options.add(new McqOption("o1", "q1", "Single choice", true, 1));

        ValidationResult result = McqValidator.validate("Sample question?", options);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
    }

    @Test
    public void testBlankOptionTextFails() {
        options.add(new McqOption("o1", "q1", "Valid option", true, 1));
        options.add(new McqOption("o2", "q1", "   ", false, 2));

        ValidationResult result = McqValidator.validate("Sample question?", options);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
        assertTrue(result.getMessage().contains("Option 2"));
    }

    @Test
    public void testDuplicateOptionsFails() {
        options.add(new McqOption("o1", "q1", "Tehran", true, 1));
        options.add(new McqOption("o2", "q1", "Tehran", false, 2));

        ValidationResult result = McqValidator.validate("What is the capital?", options);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
        assertTrue(result.getMessage().toLowerCase().contains("duplicate"));
    }

    @Test
    public void testDuplicateOptionsCaseInsensitiveFails() {
        options.add(new McqOption("o1", "q1", "Shiraz", true, 1));
        options.add(new McqOption("o2", "q1", "shiraz", false, 2));

        ValidationResult result = McqValidator.validate("Which city is known for poetry?", options);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
        assertTrue(result.getMessage().toLowerCase().contains("duplicate"));
    }

    @Test
    public void testDuplicateOptionsWithPaddingSpacesFails() {
        options.add(new McqOption("o1", "q1", "Isfahan", true, 1));
        options.add(new McqOption("o2", "q1", "  Isfahan  ", false, 2));

        ValidationResult result = McqValidator.validate("Which city has Si-o-se-pol?", options);
        assertFalse(result.isValid());
        assertEquals("options", result.getField());
    }

    @Test
    public void testNoCorrectOptionFails() {
        options.add(new McqOption("o1", "q1", "Option A", false, 1));
        options.add(new McqOption("o2", "q1", "Option B", false, 2));

        ValidationResult result = McqValidator.validate("Sample prompt?", options);
        assertFalse(result.isValid());
        assertEquals("correctOption", result.getField());
    }

    @Test
    public void testMultipleCorrectOptionsFails() {
        options.add(new McqOption("o1", "q1", "Option A", true, 1));
        options.add(new McqOption("o2", "q1", "Option B", true, 2));

        ValidationResult result = McqValidator.validate("Sample prompt?", options);
        assertFalse(result.isValid());
        assertEquals("correctOption", result.getField());
    }

    @Test
    public void testPersianRtlPromptAndOptionsPasses() {
        options.add(new McqOption("o1", "q1", "کتاب", true, 1));
        options.add(new McqOption("o2", "q1", "دفتر", false, 2));
        options.add(new McqOption("o3", "q1", "قلم", false, 3));

        ValidationResult result = McqValidator.validate("کدام کلمه به معنای کتاب است؟", options);
        assertTrue(result.isValid());
    }
}

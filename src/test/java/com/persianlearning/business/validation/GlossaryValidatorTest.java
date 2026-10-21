package com.persianlearning.business.validation;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GlossaryValidatorTest {

    private static GlossaryValidator validator;
    private ValidationResult result;

    // runs once before all tests so sabko ek glossaryvalidator a object mil gya hai now 
    @BeforeAll
    public static void setUpAll() {
        validator = new GlossaryValidator();
    }

    // end par this will run 
    @AfterAll
    public static void tearDownAll() {
        validator = null;
    }

    // give each test fresh data so they dont mess with each other neccaryy note 
    @BeforeEach
    public void setUp() {
        result = null;
    }

    
    @AfterEach
    public void tearDown() {
        result = null;
    }

    // im testing for valid paths and basically empty fields rn only bss

    @Test
    public void testNullPersianFails() {
        result = validator.validateEntry(null, "ہیلو");
        assertFalse(result.isValid());
        assertEquals("persian", result.getField());
        assertNotNull(result.getMessage());
    }

    @Test
    public void testEmptyPersianFails() {
        result = validator.validateEntry("", "ہیلو");
        assertFalse(result.isValid());
        assertEquals("persian", result.getField());
    }

    @Test
    public void testSingleSpacePersianFails() {
        result = validator.validateEntry(" ", "ہیلو");
        assertFalse(result.isValid());
        assertEquals("persian", result.getField());
    }

    @Test
    public void testNoBreakSpacePersianFails() {
        result = validator.validateEntry("\u00A0", "ہیلو");
        assertFalse(result.isValid());
        assertEquals("persian", result.getField());
    }

    @Test
    public void testZeroWidthNonJoinerPersianFails() {
        result = validator.validateEntry("\u200C", "ہیلو");
        assertFalse(result.isValid());
        assertEquals("persian", result.getField());
    }

    @Test
    public void testValidEntryPasses() {
        result = validator.validateEntry("سلام", "ہیلو");
        assertTrue(result.isValid());
        assertNull(result.getField());
        assertNull(result.getMessage());
    }

    @Test
    public void testSpaceBeforeLetterStillPasses() {
        result = validator.validateEntry(" سلام", "ہیلو");
        assertTrue(result.isValid());
    }

    @Test
    public void testEmptyUrduFails() {
        result = validator.validateEntry("سلام", "");
        assertFalse(result.isValid());
        assertEquals("urdu", result.getField());
        assertNotNull(result.getMessage());
    }

    // im doing more checks just to verify it incase somethign wrong

    @Test
    public void testNullUrduFails() {
        result = validator.validateEntry("سلام", null);
        assertFalse(result.isValid());
        assertEquals("urdu", result.getField());
    }

    @Test
    public void testSpacesAndNewlineOnlyUrduFails() {
        result = validator.validateEntry("سلام", "  \n ");
        assertFalse(result.isValid());
        assertEquals("urdu", result.getField());
    }

    @Test
    public void testInvisibleCharactersOnlyUrduFails() {
        result = validator.validateEntry("سلام", "\u200F\u00A0\u200C");
        assertFalse(result.isValid());
        assertEquals("urdu", result.getField());
    }

    @Test
    public void testBothMissingReportsPersianFirst() {
        result = validator.validateEntry("", "");
        assertFalse(result.isValid());
        assertEquals("persian", result.getField());
    }

    @Test
    public void testWordWithZeroWidthNonJoinerInsideTextPasses() {
        result = validator.validateEntry("می\u200Cروم", "میں جاتا ہوں");
        assertTrue(result.isValid());
    }

    @Test
    public void testErrorMessagesExplainTheProblem() {
        assertTrue(validator.validateEntry(" ", "x").getMessage().toLowerCase().contains("empty"));
        assertTrue(validator.validateEntry("x", " ").getMessage().toLowerCase().contains("empty"));
    }
}
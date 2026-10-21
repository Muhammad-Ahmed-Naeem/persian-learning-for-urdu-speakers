package com.persianlearning.business.validation;
//checks if both persian word and urdu meaning are filled
public class GlossaryValidator {

    public ValidationResult validateEntry(String persian, String urdu) {
    	// check persian first so we dont show both errors at once
    	if (isBlank(persian)) {
            return ValidationResult.error("persian",
                    "Persian word cannot be empty. Please enter the Persian word."); //cdf
        }
        if (isBlank(urdu)) {
            return ValidationResult.error("urdu",
                    "Urdu meaning cannot be empty. Please enter the Urdu meaning.");
        }
        return ValidationResult.ok();
    }
 // trim() misses some invisible chars too, so check those
    private boolean isBlank(String text) {
        if (text == null) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!(Character.isWhitespace(c)
                    || Character.isSpaceChar(c)
                    || Character.getType(c) == Character.FORMAT)) {
                return false;
            }
        }
        return true;
    }
    
    
}

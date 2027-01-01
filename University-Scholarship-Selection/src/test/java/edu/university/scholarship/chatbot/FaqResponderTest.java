package edu.university.scholarship.chatbot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FaqResponderTest {
    @Test
    public void answersKnownTopicsInAnyLetterCase() {
        assertTrue(FaqResponder.answer("How do students APPLY?").contains("do not apply"));
        assertTrue(FaqResponder.answer("How are candidates selected?").contains("minimum GPA"));
        assertTrue(FaqResponder.answer("Will I get an email?").contains("emailed"));
        assertTrue(FaqResponder.answer("When is my payment ready?").contains("payment check"));
    }

    @Test
    public void usesTheSameFallbackForUnknownAndEmptyQuestions() {
        String fallback = FaqResponder.answer("What is the weather?");
        assertTrue(fallback.contains("contact the scholarship office"));
        assertEquals(fallback, FaqResponder.answer(""));
        assertEquals(fallback, FaqResponder.answer(null));
    }
}

package com.sedu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class GradeCsvTest {
    @Test
    public void exportsOnlySelectedClassAndQuotesCsvValues() {
        GradeEntry selected = new GradeEntry(
                "Biology",
                "ST-12",
                "Lee, \"Sam\"",
                "Unit 1\nQuiz",
                "8",
                "10",
                0L);
        GradeEntry otherClass = new GradeEntry(
                "History", "ST-13", "Ari", "Essay", "9", "10", 0L);

        String csv = GradeCsv.forClass(
                Arrays.asList(selected, otherClass), "Biology");

        assertTrue(csv.startsWith(
                "Class,Student ID,Student name,Assignment,Score,Maximum,Recorded at\n"));
        assertTrue(csv.contains("\"Biology\",\"ST-12\",\"Lee, \"\"Sam\"\"\",\"Unit 1\nQuiz\",\"8\",\"10\""));
        assertTrue(!csv.contains("History"));
    }

    @Test
    public void exportsHeaderWhenClassHasNoGrades() {
        assertEquals(
                "Class,Student ID,Student name,Assignment,Score,Maximum,Recorded at\n",
                GradeCsv.forClass(Collections.<GradeEntry>emptyList(), "Biology"));
    }

    @Test
    public void protectsSpreadsheetFormulaCells() {
        GradeEntry formula = new GradeEntry(
                "Biology", "ST-12", "=HYPERLINK(\"https://example.com\")",
                "  =1+1", "8", "10", 0L);

        String csv = GradeCsv.forClass(Collections.singletonList(formula), "Biology");

        assertTrue(csv.contains("\"'=HYPERLINK(\"\"https://example.com\"\")\""));
        assertTrue(csv.contains("\"'  =1+1\""));
    }
}

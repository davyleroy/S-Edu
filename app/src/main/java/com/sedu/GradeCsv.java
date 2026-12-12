package com.sedu;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

final class GradeCsv {
    private GradeCsv() {}

    static String forClass(List<GradeEntry> entries, String className) {
        StringBuilder csv = new StringBuilder(
                "Class,Student ID,Student name,Assignment,Score,Maximum,Recorded at\n");
        DateFormat dateFormat = DateFormat.getDateTimeInstance(
                DateFormat.SHORT, DateFormat.SHORT);
        for (GradeEntry entry : entries) {
            if (!entry.className.equals(className)) {
                continue;
            }
            csv.append(row(entry.className))
                    .append(',').append(row(entry.studentId))
                    .append(',').append(row(entry.studentName))
                    .append(',').append(row(entry.assignment))
                    .append(',').append(row(entry.score))
                    .append(',').append(row(entry.maximum))
                    .append(',').append(row(dateFormat.format(new Date(entry.recordedAt))))
                    .append('\n');
        }
        return csv.toString();
    }

    private static String row(String value) {
        String safe = value == null ? "" : value;
        int firstNonWhitespace = 0;
        while (firstNonWhitespace < safe.length()
                && Character.isWhitespace(safe.charAt(firstNonWhitespace))) {
            firstNonWhitespace++;
        }
        if (firstNonWhitespace < safe.length()
                && "=+-@".indexOf(safe.charAt(firstNonWhitespace)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}

package com.sedu;

final class GradeEntry {
    final String className;
    final String studentId;
    final String studentName;
    final String assignment;
    final String score;
    final String maximum;
    final long recordedAt;

    GradeEntry(
            String className,
            String studentId,
            String studentName,
            String assignment,
            String score,
            String maximum,
            long recordedAt) {
        this.className = className;
        this.studentId = studentId;
        this.studentName = studentName;
        this.assignment = assignment;
        this.score = score;
        this.maximum = maximum;
        this.recordedAt = recordedAt;
    }
}

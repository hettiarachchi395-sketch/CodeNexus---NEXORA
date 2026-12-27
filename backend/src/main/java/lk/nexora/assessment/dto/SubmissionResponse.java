package lk.nexora.assessment.dto;

import lk.nexora.assessment.model.Submission;

import java.time.Instant;

/** One submitted work, as the assignment's instructor sees it. */
public record SubmissionResponse(
        Long id,
        String studentName,
        Instant submittedAt,
        String code,
        String explanation,
        MediaInfo media,
        GradeResponse grade
) {
    /** About the file only. The bytes are downloaded separately. */
    public record MediaInfo(String name, String type, long size) {
        public static MediaInfo from(Submission s) {
            return s.mediaType == null ? null : new MediaInfo(s.mediaName, s.mediaType, s.mediaSize);
        }
    }

    /** One line in the instructor's list. */
    public record Row(Long id, String studentName, Instant submittedAt, GradeResponse.State gradeState,
                      Integer total) {
    }
}

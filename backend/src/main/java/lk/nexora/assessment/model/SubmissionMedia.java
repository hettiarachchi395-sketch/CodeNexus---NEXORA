package lk.nexora.assessment.model;

import jakarta.persistence.*;

/**
 * The photo or video of one submission, kept apart so that lists never load large files.
 * The column is "bytea". Do not add @Lob, and do not use a large length: both change the column type.
 */
@Entity
@Table(name = "assessment_submission_media")
public class SubmissionMedia {

    public static final int MAX_BYTES = 20 * 1024 * 1024;

    @Id
    @Column(name = "submission_id")
    public Long submissionId;

    @Column(nullable = false, columnDefinition = "bytea")
    public byte[] data;

    protected SubmissionMedia() {
    }

    public SubmissionMedia(Long submissionId, byte[] data) {
        this.submissionId = submissionId;
        this.data = data;
    }
}

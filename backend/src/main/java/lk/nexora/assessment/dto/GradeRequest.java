package lk.nexora.assessment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * What the instructor may send. There is no total: the server adds it up.
 * Marks are BigDecimal so that 2.5 is refused, not silently cut to 2.
 *
 * @param version         the grade version on screen, or nothing for a first grade
 * @param workSubmittedAt the submittedAt of the work on screen
 * @param marks           marking part id to marks
 */
public record GradeRequest(
        Long version,
        Instant workSubmittedAt,
        Map<Long, BigDecimal> marks,
        String feedback,
        boolean publish
) {
}

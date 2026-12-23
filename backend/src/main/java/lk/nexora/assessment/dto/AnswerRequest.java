package lk.nexora.assessment.dto;

/** selectedOption is 0 to 3, or empty when the question has no answer yet. */
public record AnswerRequest(Integer selectedOption, boolean markedForReview) {
}

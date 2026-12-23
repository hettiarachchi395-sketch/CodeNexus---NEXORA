package lk.nexora.assessment.dto;

import java.util.List;

/** One student's marks per course and topic, added up over every submitted quiz. */
public record TopicScoresResponse(int weakTopicPercent, List<CourseScores> courses) {
    public record CourseScores(String courseId, String courseName, List<ResultResponse.TopicScore> topics) {
    }
}

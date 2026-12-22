package lk.nexora.assessment.dto;

import java.util.List;

public record CourseOption(String id, String name, List<TopicOption> topics) {
    public record TopicOption(Long id, String name) {
    }
}

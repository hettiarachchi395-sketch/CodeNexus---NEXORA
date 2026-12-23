import Message from "./Message.jsx";

/** Marks per course and topic, added up by the server over all submitted quizzes. */
export default function TopicScoresCard({ scores, error }) {
  return (
    <section className="space-y-4 rounded-2xl bg-white p-[22px]">
      <h2 className="text-lg font-bold">Topic scores</h2>
      {error && <Message>{error}</Message>}
      {!error && !scores && <p className="text-sm text-[#5F6B8C]">Loading scores...</p>}
      {scores?.courses.length === 0 && (
        <p className="text-sm text-[#5F6B8C]">Topic scores appear after you submit a quiz.</p>
      )}
      {scores?.courses.map((course) => (
        <div key={course.courseId} className="space-y-3">
          <h3 className="text-[13px] font-semibold text-[#5F6B8C]">{course.courseName}</h3>
          {course.topics.map((topic) => (
            <div key={topic.name} className="space-y-1.5">
              <div className="flex justify-between gap-3 text-sm">
                <span className="min-w-0 break-words">{topic.name}</span>
                <span className="whitespace-nowrap font-semibold">
                  {topic.percent}%{topic.weak && <span className="text-[#8A4B00]">, weak</span>}
                </span>
              </div>
              <div className="h-2 rounded-full bg-[#E6ECFB]">
                <div
                  className={`h-2 rounded-full ${topic.weak ? "bg-[#D9730D]" : "bg-[#5069ef]"}`}
                  style={{ width: `${topic.percent}%` }}
                />
              </div>
            </div>
          ))}
        </div>
      ))}
      {scores?.courses.length > 0 && (
        <p className="text-[13px] leading-normal text-[#5F6B8C]">
          Topics under {scores.weakTopicPercent}% are weak and shown in orange.
        </p>
      )}
    </section>
  );
}

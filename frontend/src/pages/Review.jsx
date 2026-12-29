import React, { useState, useEffect } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import * as Icons from "lucide-react";
import { Card, Notice, Section } from "../components/ui.jsx";
import {
  getCourseById,
  getStudentEnrollments,
  submitCourseReview,
} from "../courseHardwareApi.js";

const { Star } = Icons;

export default function Review({ setReviews }) {
  const { id } = useParams();
  const nav = useNavigate();

  const [course, setCourse] = useState(null);
  const [enrollment, setEnrollment] = useState(null);
  const [loading, setLoading] = useState(true);
  const [stars, setStars] = useState(5);
  const [text, setText] = useState(
    "This course helped me understand the practical activities and projects.",
  );
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState("");

  const auth = JSON.parse(localStorage.getItem("nexora-demo-auth") || "null");
  const studentId = auth?.email || auth?.id || "student-demo-1";
  const studentName = auth?.name || "Student";

  useEffect(() => {
    setLoading(true);
    Promise.all([
      getCourseById(id),
      getStudentEnrollments(studentId).catch(() => []),
    ])
      .then(([cData, eList]) => {
        setCourse(cData);
        const found = (eList || []).find((e) => e.courseId === id);
        setEnrollment(found || null);
      })
      .catch((err) => console.error("Review page load error:", err))
      .finally(() => setLoading(false));
  }, [id, studentId]);

  if (loading) return <p className="muted p-8">Checking course completion...</p>;
  if (!course) return <p className="muted p-8">Course not found.</p>;

  if (!enrollment?.completed) {
    return (
      <Section
        title="Review locked"
        subtitle="Complete 100% of the course to leave a review."
      >
        <Link className="btn" to={"/student/courses/" + id}>
          Back to course
        </Link>
      </Section>
    );
  }

  const handleSubmit = async () => {
    setSubmitting(true);
    setErrorMsg("");
    try {
      await submitCourseReview(id, {
        studentId,
        studentName,
        rating: stars,
        comment: text.trim(),
      });
      if (setReviews) {
        setReviews((s) => ({ ...s, [id]: { stars, text: text.trim() } }));
      }
      nav("/student/courses/" + id);
    } catch (err) {
      setErrorMsg(err.message || "Failed to submit review.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Section
      title={"Review " + course.name}
      subtitle="Course completed (100%) - Your feedback updates the course rating."
    >
      {errorMsg && <Notice>{errorMsg}</Notice>}

      <Card>
        <h3 className="panel-title">Give your course a rating</h3>
        <div className="my-5 flex gap-2">
          {[1, 2, 3, 4, 5].map((n) => (
            <button
              key={n}
              type="button"
              onClick={() => setStars(n)}
              aria-label={n + " stars"}
            >
              <Star
                size={35}
                fill={n <= stars ? "#eeb943" : "none"}
                color="#eeb943"
              />
            </button>
          ))}
        </div>

        <label className="block font-semibold">
          Write your review
          <textarea
            className="field mt-3"
            rows={5}
            value={text}
            onChange={(e) => setText(e.target.value)}
          />
        </label>

        <button
          className="btn mt-5"
          disabled={!text.trim() || submitting}
          onClick={handleSubmit}
        >
          {submitting ? "Submitting..." : "Submit rating & review"}
        </button>
      </Card>
    </Section>
  );
}

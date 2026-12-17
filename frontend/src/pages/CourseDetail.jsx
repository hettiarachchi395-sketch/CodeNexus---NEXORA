import React, { useState, useEffect } from "react";
import { Link, useParams } from "react-router-dom";
import * as Icons from "lucide-react";
import { Card, Notice, Section } from "../components/ui.jsx";
import {
  getCourseById,
  getKitByCourseId,
  getCourseReviews,
  getStudentEnrollments,
  enrollFreeCourse,
  markCourseCompleted,
} from "../courseHardwareApi.js";

const { ArrowRight, CheckCircle2, Star } = Icons;
const money = (n) => "LKR " + Number(n).toLocaleString("en-LK");

export default function CourseDetail() {
  const { id } = useParams();
  const [course, setCourse] = useState(null);
  const [kit, setKit] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [enrollment, setEnrollment] = useState(null);
  const [loading, setLoading] = useState(true);
  const [msg, setMsg] = useState("");

  // Demo student ID (connects cleanly until full JWT auth module is merged)
  const auth = JSON.parse(localStorage.getItem("nexora-demo-auth") || "null");
  const studentId = auth?.email || auth?.id || "student-demo-1";

  useEffect(() => {
    setLoading(true);
    Promise.all([
      getCourseById(id),
      getKitByCourseId(id).catch(() => null),
      getCourseReviews(id).catch(() => []),
      getStudentEnrollments(studentId).catch(() => []),
    ])
      .then(([cData, kData, rData, eList]) => {
        setCourse(cData);
        setKit(kData);
        setReviews(rData || []);
        const found = (eList || []).find((e) => e.courseId === id);
        setEnrollment(found || null);
      })
      .catch((err) => console.error("Error loading course detail:", err))
      .finally(() => setLoading(false));
  }, [id, studentId]);

  const handleEnroll = async () => {
    try {
      const saved = await enrollFreeCourse(id, studentId);
      setEnrollment(saved);
      setMsg("Successfully enrolled for free!");
    } catch (e) {
      setMsg("Error: " + e.message);
    }
  };

  const handleComplete = async () => {
    try {
      const saved = await markCourseCompleted(id, studentId);
      setEnrollment(saved);
      setMsg("Course marked 100% complete! Review is now unlocked.");
    } catch (e) {
      setMsg("Error: " + e.message);
    }
  };

  if (loading) return <p className="muted p-8">Loading course...</p>;
  if (!course) return <p className="muted p-8">Course not found.</p>;

  const progress = enrollment?.progressPercent || 0;
  const completed = Boolean(enrollment?.completed);

  return (
    <Section
      title={course.name}
      subtitle={`${course.moduleCount || 0} modules · ${course.skillLevel} · Instructor: ${course.instructorName || "NEXORA Team"}`}
      action={
        <Link className="btn-light" to="/student/courses">
          All courses
        </Link>
      }
    >
      {msg && <Notice>{msg}</Notice>}

      <div className="grid gap-5 xl:grid-cols-[2fr_1fr]">
        <Card>
          <div className="mb-4 flex items-center gap-2 text-amber-500 font-bold">
            <Star size={18} fill="currentColor" />
            <span>{Number(course.averageRating || 0).toFixed(1)}</span>
            <span className="text-sm font-normal text-[#64748b]">
              ({course.reviewCount || 0} reviews)
            </span>
          </div>

          <h3 className="panel-title">Course overview</h3>
          <p className="muted mt-2">{course.description}</p>

          <div className="my-5 progress">
            <div style={{ width: progress + "%" }} />
          </div>
          <p className="text-sm font-semibold">{progress}% complete</p>

          <div className="mt-5 flex flex-wrap gap-2">
            {!enrollment ? (
              <button className="btn" onClick={handleEnroll}>
                Enroll Free
              </button>
            ) : (
              <>
                <Link className="btn" to="/student/learning">
                  Continue learning
                </Link>
                {!completed ? (
                  <button className="btn-light" onClick={handleComplete}>
                    <CheckCircle2 size={16} /> Mark 100% Complete
                  </button>
                ) : (
                  <Link className="btn-light" to={"/student/review/" + course.id}>
                    Rate & review
                  </Link>
                )}
              </>
            )}
          </div>

          {reviews.length > 0 && (
            <div className="mt-7 border-t pt-5">
              <h4 className="mb-3 font-bold">Student Reviews</h4>
              <div className="space-y-3">
                {reviews.map((r) => (
                  <div key={r.id} className="rounded-xl bg-[#f3f6ff] p-4">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold">{r.studentName || "Student"}</span>
                      <span className="flex items-center gap-1 text-sm font-bold text-amber-500">
                        <Star size={13} fill="currentColor" /> {r.rating}/5
                      </span>
                    </div>
                    <p className="muted mt-1 text-sm">{r.comment}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </Card>

        <Card>
          <h3 className="panel-title">Hardware requirements</h3>
          {kit ? (
            <>
              <p className="mt-4 font-bold text-[#455b9b]">{kit.name}</p>
              <p className="muted my-3 text-sm">{kit.componentsSummary}</p>
              <p className="mb-1 font-bold text-emerald-700">{money(kit.price)}</p>
              <p className="mb-5 text-xs text-[#64748b]">
                In stock: {kit.stockQuantity} · Sold by LiveZen Hardware Shop
              </p>
              <Link className="btn w-full" to={"/student/checkout/" + course.id}>
                Order hardware kit <ArrowRight size={16} />
              </Link>
            </>
          ) : (
            <p className="muted mt-5">
              No physical kit required. All coding resources are digital.
            </p>
          )}
          <div className="mt-7 space-y-2">
            <Link to={"/student/leaderboards/" + course.id} className="btn-light w-full">
              View course XP leaderboard
            </Link>
            <Link to="/student/quiz" className="btn-light w-full">
              Practice quiz
            </Link>
          </div>
        </Card>
      </div>
    </Section>
  );
}

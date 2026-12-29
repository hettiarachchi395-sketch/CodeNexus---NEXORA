import React, { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import * as Icons from "lucide-react";
import { Card, Notice, Section } from "../components/ui.jsx";
import { getAllCourses } from "../courseHardwareApi.js";

const { Search, Star, ArrowRight } = Icons;

const COURSE_IMAGES = {
  robotics: "https://images.unsplash.com/photo-1581092160607-ee22621dd758?w=800&q=80",
  python: "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800&q=80",
  circuits: "https://images.unsplash.com/photo-1518770660439-4636190af475?w=800&q=80",
  iot: "https://images.unsplash.com/photo-1558346490-a72e53ae2d4f?w=800&q=80",
};

const DEFAULT_COURSE_IMAGE =
  "https://images.unsplash.com/photo-1485827404703-89b55fcc595e?w=800&q=80";

export default function Catalog({ guest }) {
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [q, setQ] = useState("");
  const [level, setLevel] = useState("All");

  useEffect(() => {
    getAllCourses()
      .then((data) => setCourses(data || []))
      .catch((err) => console.error("Failed to load courses:", err))
      .finally(() => setLoading(false));
  }, []);

  const filtered = courses.filter((c) => {
    const matchesQuery =
      !q.trim() ||
      (c.name || "").toLowerCase().includes(q.toLowerCase()) ||
      (c.category || "").toLowerCase().includes(q.toLowerCase()) ||
      (c.description || "").toLowerCase().includes(q.toLowerCase());
    const matchesLevel =
      level === "All" ||
      (c.skillLevel || "").toLowerCase() === level.toLowerCase();
    return matchesQuery && matchesLevel;
  });

  return (
    <Section
      title={guest ? "Explore available courses" : "Explore exceptional courses"}
      subtitle={
        guest
          ? "Browse courses before creating your student account."
          : "Discover curated robotics, electronics and programming courses."
      }
    >
      <div className="mb-4 flex flex-wrap gap-3">
        <div className="flex min-w-[250px] flex-1 items-center gap-2 rounded-xl bg-white px-4">
          <Search size={18} className="text-[#7d91be]" />
          <input
            className="w-full bg-transparent py-3 outline-none"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Search courses by title or topic..."
          />
        </div>
        <select
          className="field !w-auto"
          value={level}
          onChange={(e) => setLevel(e.target.value)}
        >
          <option>All</option>
          <option>Beginner</option>
          <option>Intermediate</option>
          <option>Advanced</option>
        </select>
      </div>

      {loading ? (
        <p className="muted py-8 text-center">Loading courses from server...</p>
      ) : (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {filtered.map((c) => (
            <Card key={c.id} className="flex flex-col justify-between overflow-hidden !p-0">
              <div>
                <div className="relative h-44 w-full overflow-hidden bg-[#eef2ff]">
                  <img
                    src={COURSE_IMAGES[c.id] || DEFAULT_COURSE_IMAGE}
                    alt={c.name}
                    className="h-full w-full object-cover transition-transform duration-300 hover:scale-105"
                  />
                  <span className="absolute left-3 top-3 rounded-full bg-white/95 px-3 py-1 text-xs font-semibold text-[#435ed5] shadow-sm">
                    {c.category || "STEM"}
                  </span>
                  <span className="absolute right-3 top-3 flex items-center gap-1 rounded-full bg-white/95 px-2.5 py-1 text-xs font-bold text-amber-500 shadow-sm">
                    <Star size={13} fill="currentColor" />
                    {Number(c.averageRating || 0).toFixed(1)}
                    <span className="font-normal text-[#64748b]">
                      ({c.reviewCount || 0})
                    </span>
                  </span>
                </div>

                <div className="p-5 pb-0">
                  <h3 className="text-lg font-bold">{c.name}</h3>
                  <p className="muted mt-2 line-clamp-2 text-sm">{c.description}</p>
                  <p className="mt-3 text-xs text-[#64748b]">
                    {c.moduleCount || 0} modules · {c.skillLevel} ·{" "}
                    <span className="font-semibold text-emerald-600">
                      Free Enrollment
                    </span>
                  </p>
                </div>
              </div>

              <div className="p-5">
                {guest ? (
                  <Link className="btn w-full" to="/register">
                    Enroll Now <ArrowRight size={16} />
                  </Link>
                ) : (
                  <Link className="btn w-full" to={"/student/courses/" + c.id}>
                    Open workspace <ArrowRight size={16} />
                  </Link>
                )}
              </div>
            </Card>
          ))}
        </div>
      )}

      {guest && (
        <div className="mt-5">
          <Notice>
            Enroll Now redirects to Student Registration. Browsing does not require login.
          </Notice>
        </div>
      )}
    </Section>
  );
}

import React, { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import * as Icons from "lucide-react";
import { Card, Section } from "../components/ui.jsx";
import { getHomeCourses } from "../courseHardwareApi.js";

const { ArrowRight, Sparkles, Star, Trophy, Video } = Icons;

export default function GuestHome() {
  const [featured, setFeatured] = useState([]);

  useEffect(() => {
    getHomeCourses()
      .then((data) => setFeatured(data || []))
      .catch((err) => console.error("Failed to load home courses:", err));
  }, []);

  return (
    <Section
      title="The future of STEM starts here."
      subtitle="Learn. Build. Experiment. Inspire. · Interactive STEM & Robotics education"
    >
      <div className="grid min-h-[340px] overflow-hidden rounded-[28px] bg-[#435ed5] p-7 text-white lg:grid-cols-[1fr_.82fr] lg:p-10">
        <div className="flex flex-col justify-between gap-7">
          <div>
            <p className="text-xs font-bold tracking-wide text-[#dde5ff]">
              BUILD TOMORROW, TODAY
            </p>
            <h2 className="mt-8 max-w-xl text-3xl font-extrabold leading-tight lg:text-5xl">
              A universe of learning, made for young innovators.
            </h2>
            <p className="mt-6 max-w-lg text-sm text-[#e0e7ff]">
              Live lessons, hands-on robotics, coding challenges and brilliant
              discoveries in one magical place.
            </p>
          </div>
          <Link className="btn w-fit bg-[#5a76ff]" to="/catalogue">
            Explore courses <ArrowRight size={16} />
          </Link>
        </div>
        <div className="relative mt-7 overflow-hidden rounded-[28px] lg:mt-0">
          <img
            src="https://images.unsplash.com/photo-1485827404703-89b55fcc595e?w=1200&q=85"
            className="h-full min-h-64 w-full object-cover"
            alt="Robotics learning"
          />
          <div className="absolute bottom-0 left-0 right-0 bg-gradient-to-t from-[#142655]/75 px-5 py-4 text-center text-xs font-bold tracking-wide">
            ARDUINO · PYTHON · ROBOTICS
          </div>
        </div>
      </div>

      <div className="grid gap-5 pt-6 md:grid-cols-3">
        {[
          [Sparkles, "Interactive learning", "Hands-on STEM for curious minds"],
          [Video, "Virtual classroom", "Learn live with expert instructors"],
          [Trophy, "Earn experience", "Course rankings and XP rewards"],
        ].map(([Icon, t, d]) => (
          <Card key={t}>
            <Icon className="mb-6 text-nblue" size={30} />
            <h3 className="text-lg font-bold">{t}</h3>
            <p className="muted mt-2">{d}</p>
          </Card>
        ))}
      </div>

      {featured.length > 0 && (
        <div className="pt-8">
          <div className="mb-4 flex items-center justify-between">
            <h3 className="text-xl font-bold">Top Rated Courses</h3>
            <Link className="text-sm font-semibold text-nblue" to="/catalogue">
              View all →
            </Link>
          </div>
          <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-4">
            {featured.map((c) => (
              <Card key={c.id} className="flex flex-col justify-between">
                <div>
                  <div className="mb-3 flex items-center justify-between">
                    <span className="rounded-full bg-[#eef2ff] px-3 py-1 text-xs font-semibold text-[#435ed5]">
                      {c.category || "STEM"}
                    </span>
                    <span className="flex items-center gap-1 text-sm font-bold text-amber-500">
                      <Star size={14} fill="currentColor" />
                      {Number(c.averageRating || 0).toFixed(1)}
                    </span>
                  </div>
                  <h4 className="font-bold">{c.name}</h4>
                  <p className="muted mt-1 line-clamp-2 text-sm">
                    {c.description}
                  </p>
                </div>
                <div className="mt-4 flex items-center justify-between text-xs text-[#64748b]">
                  <span>{c.moduleCount || 0} modules · {c.skillLevel}</span>
                  <span className="font-semibold text-emerald-600">Free</span>
                </div>
              </Card>
            ))}
          </div>
        </div>
      )}
    </Section>
  );
}

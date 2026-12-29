
import { authPost } from '../app/authApi.js';
import React, { useState, useEffect } from "react";
import { Link, Navigate, useNavigate, useParams, useLocation } from "react-router-dom";
import * as Icons from "lucide-react";
import { useLeaderboardCourses, useCourseLeaderboard, submitDemoResult } from "../leaderboardApi.js";
import { Card, Notice, Section } from "../components/ui.jsx";
import CourseCards from "../components/CourseCards.jsx";
import { COURSES } from "../data/courses.js";
import { ASSIGNMENTS, QUIZ, DEFAULT_CODES, VIDEOS, INITIAL_ORDERS } from "../data/appData.js";
const { ArrowRight, AlertTriangle, Bell, BookOpen, Brain, CalendarDays, Camera, CameraOff, CheckCircle, CheckCircle2, ChevronRight, ClipboardList, Code2, Download, ExternalLink, FileText, Filter, GraduationCap, Hand, Home, LogIn, LogOut, MapPin, Menu, Mic, MicOff, Monitor, Package, Play, PlayCircle, Plus, RotateCcw, Search, Send, Shapes, ShoppingBag, ShoppingCart, ShieldCheck, Sparkles, Star, Trash2, Trophy, Upload, User, UserPlus, Video, X, Clock } = Icons;
const money = (n) => "LKR " + Number(n).toLocaleString("en-LK");
import PasswordField from '../components/PasswordField.jsx';

export default function LoginRegister({ mode, onLogin }) {
  const nav = useNavigate(),
    loc = useLocation(),
    course = new URLSearchParams(loc.search).get("course");
  const [name, setName] = useState(""),
    [username, setUsername] = useState(""),
    [password, setPassword] = useState(""),
    [confirm, setConfirm] = useState(""),
    [parent, setParent] = useState(""),
    [error, setError] = useState("");
  const submit = async (e) => {
  e.preventDefault();
  setError("");

  if (!username.trim() || !password) {
    setError("Username and password are required.");
    return;
  }

  if (
    mode === "register" &&
    (!name.trim() ||
      !parent.trim() ||
      password.length < 8 ||
      password !== confirm)
  ) {
    setError(
      "Enter all fields, use 8+ character password, and ensure both passwords match."
    );
    return;
  }

  try {

    if (mode === "register") {

      const response = await authPost(
        "/api/auth/register/student",
        {
          studentName: name.trim(),
          username: username.trim(),
          password,
          parentName: parent.trim()
        }
      );

      if (!response.ok) {
        setError(
          response.status === 409
            ? "Username already exists."
            : "Registration failed. Check your details."
        );
        return;
      }

      alert("Student account created successfully!");

      setPassword("");
      setConfirm("");

      nav("/login" + loc.search);
      return;
    }

    const response = await authPost("/api/auth/login", {
      username: username.trim(),
      password
    });

    if (!response.ok) {
      setError(
        response.status === 401
          ? "Invalid username or password."
          : "Login failed. Please try again."
      );
      return;
    }

    const user = await response.json();

    if (user.role !== "STUDENT") {
      const logoutResponse = await authPost("/api/auth/logout", {});

      onLogin(null);

      setError(
        logoutResponse.ok
          ? "Please use a student account."
          : "Unable to end the session."
      );

      return;
    }

    onLogin(user);

    nav(course
      ? "/student/courses/" + encodeURIComponent(course)
      : "/student");

  } catch (error) {
    setError("Unable to connect to the server.");
  }
};
  return (
    <Section
      title={
        mode === "register"
          ? "Create your student account"
          : "Welcome back to NEXORA"
      }
      subtitle={
        mode === "register"
          ? "Register as a student to begin your STEM journey."
          : "Sign in to your student learning workspace."
      }
    >
      <div className="grid gap-6 xl:grid-cols-[2fr_1fr]">
        <Card>
          <form className="space-y-4" onSubmit={submit}>
            {mode === "register" && (
              <>
                <label className="block text-sm font-semibold">
                  Full name
                  <input
                    className="field mt-2"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="Alex Fernando"
                  />
                </label>
              </>
            )}
            <label className="block text-sm font-semibold">
              Username
              <input
                className="field mt-2"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Choose username"
              />
            </label>
            <div className="text-sm font-semibold">
  <label htmlFor="studentPassword">Password</label>

  <PasswordField
    id="studentPassword"
    className="field"
    wrapperClassName="mt-2"
    value={password}
    onChange={(e) => setPassword(e.target.value)}
    placeholder="Your password"
    autoComplete={mode === "register" ? "new-password" : "current-password"}
    required
  />
</div>
            {mode === "register" && (
              <>
             <div className="text-sm font-semibold">
  <label htmlFor="studentConfirm">
    Retype your password
  </label>

  <PasswordField
    id="studentConfirm"
    className="field"
    wrapperClassName="mt-2"
    value={confirm}
    onChange={(e) => setConfirm(e.target.value)}
    placeholder="Confirm password"
    autoComplete="new-password"
    required
  />
</div>
                <label className="block text-sm font-semibold">
                  Parent's full name
                  <input
                    className="field mt-2"
                    value={parent}
                    onChange={(e) => setParent(e.target.value)}
                    placeholder="Parent's full name"
                  />
                </label>
              </>
            )}
            {error && (
              <p role="alert" className="text-sm text-red-600">
                {error}
              </p>
            )}
            <button className="btn w-full" type="submit">
              {mode === "register"
                ? "Create student account"
                : "Sign in as student"}{" "}
              <ArrowRight size={16} />
            </button>
            {mode === "login" && (
  <p className="text-sm">
    <Link
      className="font-semibold text-nblue"
      to="/student/forgot-password"
    >
      Forgot password?
    </Link>
  </p>
)}
            <p className="muted">
              {mode === "register" ? (
                <>
                  Already registered?{" "}
                  <Link className="font-semibold text-nblue" to="/login">
                    Sign in instead
                  </Link>
                </>
              ) : (
                <>
                  New student?{" "}
                  <Link className="font-semibold text-nblue" to="/register">
                    Create an account
                  </Link>
                </>
              )}
            </p>
          </form>
        </Card>
        <Card>
          <GraduationCap size={35} className="mb-5 text-nblue" />
          <h3 className="panel-title">Your learning adventure awaits</h3>
          <p className="muted mt-3">
            Access programming, robotics, live classes, projects, XP and quizzes
            after registration.
          </p>
        </Card>
      </div>
    </Section>
  );
}

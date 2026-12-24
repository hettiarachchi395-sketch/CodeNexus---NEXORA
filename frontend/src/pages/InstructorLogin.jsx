import React from "react";
import RoleLogin from "./RoleLogin.jsx";

export default function InstructorLogin() {
  return (
    <RoleLogin
      role="INSTRUCTOR"
      title="Instructor"
      description="Teaching, grading, and learner analytics"
      registerPath="/instructor/register"
    />
  );
}
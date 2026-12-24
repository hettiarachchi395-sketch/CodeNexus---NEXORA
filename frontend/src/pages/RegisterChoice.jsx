import { Link, useLocation } from 'react-router-dom';
import {
  GraduationCap,
  Users,
  Presentation,
  Settings,
  ArrowRight
} from 'lucide-react';

import { Section, Card } from '../components/ui.jsx';

function RegisterChoice() {

  const { search } = useLocation();

  const roles = [
    {
      title: 'Register as Student',
      description: 'Create a student learner profile',
      icon: GraduationCap,
      color: 'bg-indigo-100 text-indigo-700',
      path: '/student/register' + search
    },
    {
      title: 'Register as Parent',
      description: 'Link children and monitor learning',
      icon: Users,
      color: 'bg-sky-100 text-sky-700',
      path: '/parent/register'
    },
    {
      title: 'Register as Instructor',
      description: 'Apply to deliver engaging classes',
      icon: Presentation,
      color: 'bg-purple-100 text-purple-700',
      path: "/instructor/register"
    },
    {
      title: 'Register as Admin',
      description: 'Administrator account request',
      icon: Settings,
      color: 'bg-emerald-100 text-emerald-700',
      path: '/admin/register'
    }
  ];

  return (
    <Section
      title="Choose your learning journey"
      subtitle="Sign up for Student, Parent, Instructor or Administrator"
    >

      <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">

        {roles.map((role) => {

          const Icon = role.icon;

          return (
            <Card key={role.title}>

              <div className={`inline-flex rounded-xl p-3 ${role.color}`}>
                <Icon size={24} />
              </div>

              <h3 className="mt-3 font-bold text-slate-800">
                {role.title}
              </h3>

              <p className="muted mt-2">
                {role.description}
              </p>

              {role.path ? (
                <Link
                  to={role.path}
                  className="mt-4 inline-flex items-center gap-2
                  rounded-lg bg-indigo-50 px-4 py-3
                  text-sm font-semibold text-slate-700"
                >
                  Open workspace <ArrowRight size={15} />
                </Link>
              ) : (
                <button
                  type="button"
                  disabled
                  className="mt-4 rounded-lg bg-indigo-50
                  px-4 py-3 text-sm text-slate-500"
                >
                  Coming soon
                </button>
              )}

            </Card>
          );
        })}

      </div>

      <Link to="/login" className="btn mt-12 inline-flex">
        Already registered? Sign in
      </Link>

    </Section>
  );
}

export default RegisterChoice;
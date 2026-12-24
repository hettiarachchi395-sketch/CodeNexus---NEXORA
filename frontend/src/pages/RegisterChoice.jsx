import { Link, useLocation } from 'react-router-dom';
import {
  GraduationCap,
  Users,
  Presentation,
  Settings,
  ArrowRight
} from 'lucide-react';

import { Section, Card } from '../components/ui.jsx';

function RegisterChoice({ mode = 'register' }) {

  const { search } = useLocation();

  const isLogin = mode === 'login';
  const action = isLogin ? 'Sign in' : 'Register';

  const roles = [
    {
      name: 'Student',
      description: isLogin
        ? 'Access your learning workspace'
        : 'Create a student learner profile',
      icon: GraduationCap,
      color: 'bg-indigo-100 text-indigo-700',
      path: `/student/${mode}${search}`
    },
    {
      name: 'Parent',
      description: isLogin
        ? 'Monitor your children and their progress'
        : 'Link children and monitor learning',
      icon: Users,
      color: 'bg-sky-100 text-sky-700',
      path: `/parent/${mode}`
    },
    {
      name: 'Instructor',
      description: isLogin
        ? 'Access your teaching workspace'
        : 'Apply to deliver engaging classes',
      icon: Presentation,
      color: 'bg-purple-100 text-purple-700',
      path: `/instructor/${mode}`
    },
    {
      name: 'Admin',
      description: isLogin
        ? 'Manage accounts and applications'
        : 'Administrator account request',
      icon: Settings,
      color: 'bg-emerald-100 text-emerald-700',
      path: `/admin/${mode}`
    }
  ];

  return (
    <Section
      title={
        isLogin
          ? 'Choose your workspace'
          : 'Choose your learning journey'
      }
      subtitle={
        isLogin
          ? 'Sign in as Student, Parent, Instructor or Administrator'
          : 'Sign up for Student, Parent, Instructor or Administrator'
      }
    >

      <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">

        {roles.map((role) => {

          const Icon = role.icon;

          return (
            <Card key={role.name}>

              <div className={`inline-flex rounded-xl p-3 ${role.color}`}>
                <Icon size={24} />
              </div>

              <h3 className="mt-3 font-bold text-slate-800">
                {action} as {role.name}
              </h3>

              <p className="muted mt-2">
                {role.description}
              </p>

              <Link
                to={role.path}
                className="mt-4 inline-flex items-center gap-2
                rounded-lg bg-indigo-50 px-4 py-3
                text-sm font-semibold text-slate-700"
              >
                Open workspace <ArrowRight size={15} />
              </Link>

            </Card>
          );
        })}

      </div>

      <Link
        to={(isLogin ? '/register' : '/login') + search}
        className="btn mt-12 inline-flex"
      >
        {isLogin
          ? 'New here? Create an account'
          : 'Already registered? Sign in'}
      </Link>

    </Section>
  );
}

export default RegisterChoice;
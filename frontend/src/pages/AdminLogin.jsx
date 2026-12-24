import RoleLogin from './RoleLogin.jsx';

function AdminLogin() {
  return (
    <RoleLogin
      role="ADMIN"
      title="Admin"
      description="Access policies and system governance"
      registerPath="/admin/register"
    />
  );
}

export default AdminLogin;
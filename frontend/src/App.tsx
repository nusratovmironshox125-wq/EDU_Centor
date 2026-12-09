import type { ReactNode } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router';
import { useAuth, type Role } from './auth/AuthContext';
import { Layout } from './components/Layout';
import { Spinner } from './components/ui';
import { AssignmentPage } from './pages/AssignmentPage';
import { CoursesPage } from './pages/CoursesPage';
import { DashboardPage } from './pages/DashboardPage';
import { DebtorsPage } from './pages/DebtorsPage';
import { GradesPage } from './pages/GradesPage';
import { GroupPage } from './pages/group/GroupPage';
import { GroupsPage, MyGroupsPage } from './pages/GroupsPage';
import { LoginPage } from './pages/LoginPage';
import { MyPaymentsPage } from './pages/MyPaymentsPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { PaymentsPage } from './pages/PaymentsPage';
import { QuizPage } from './pages/QuizPage';
import { RiskPage } from './pages/RiskPage';
import { TelegramPage } from './pages/TelegramPage';
import { UsersPage } from './pages/UsersPage';
import { VideoPage } from './pages/VideoPage';

/** Pages need a signed-in user; the backend checks roles again on every call. */
function RequireUser({ children }: { children: ReactNode }) {
  const { user, ready } = useAuth();
  const location = useLocation();
  if (!ready) return <Spinner />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <>{children}</>;
}

function Only({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const { user } = useAuth();
  return user?.role && roles.includes(user.role) ? <>{children}</> : <Navigate to="/" replace />;
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        element={
          <RequireUser>
            <Layout />
          </RequireUser>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="users" element={<Only roles={['ADMIN']}><UsersPage /></Only>} />
        <Route path="courses" element={<Only roles={['ADMIN']}><CoursesPage /></Only>} />
        <Route path="groups" element={<Only roles={['ADMIN', 'TEACHER']}><GroupsPage /></Only>} />
        <Route path="groups/:groupId" element={<Only roles={['ADMIN', 'TEACHER', 'STUDENT']}><GroupPage /></Only>} />
        <Route path="my-groups" element={<Only roles={['STUDENT']}><MyGroupsPage /></Only>} />
        <Route path="assignments/:id" element={<Only roles={['ADMIN', 'TEACHER', 'STUDENT']}><AssignmentPage /></Only>} />
        <Route path="assignments/:id/quiz" element={<Only roles={['STUDENT']}><QuizPage /></Only>} />
        <Route path="videos/:id" element={<Only roles={['ADMIN', 'TEACHER', 'STUDENT']}><VideoPage /></Only>} />
        <Route path="payments" element={<Only roles={['ADMIN']}><PaymentsPage /></Only>} />
        <Route path="debtors" element={<Only roles={['ADMIN']}><DebtorsPage /></Only>} />
        <Route path="risk" element={<Only roles={['ADMIN', 'TEACHER']}><RiskPage /></Only>} />
        <Route path="grades" element={<Only roles={['STUDENT', 'PARENT']}><GradesPage /></Only>} />
        <Route path="my-payments" element={<Only roles={['STUDENT', 'PARENT']}><MyPaymentsPage /></Only>} />
        <Route path="telegram" element={<Only roles={['PARENT']}><TelegramPage /></Only>} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

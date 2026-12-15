import { lazy } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { Compass } from 'lucide-react'
import { Link } from 'react-router-dom'
import AppLayout from './components/layout/AppLayout'
import ProtectedRoute, { PantallaCarga } from './components/ProtectedRoute'
import { useAuth } from './context/AuthContext'
import { destinoDe } from './constants/roles'
import LoginPage from './pages/auth/LoginPage'
import ChangePasswordPage from './pages/auth/ChangePasswordPage'
import VerifyCertificatePage from './pages/public/VerifyCertificatePage'

const AdminDashboardPage = lazy(() => import('./pages/admin/AdminDashboardPage'))
const UsersPage = lazy(() => import('./pages/admin/UsersPage'))
const AuditPage = lazy(() => import('./pages/admin/AuditPage'))
const ReportsPage = lazy(() => import('./pages/admin/ReportsPage'))
const CertificatesPage = lazy(() => import('./pages/admin/CertificatesPage'))
const CoursesPage = lazy(() => import('./pages/admin/CoursesPage'))
const LibraryPage = lazy(() => import('./pages/shared/LibraryPage'))
const InstructorDashboardPage = lazy(() => import('./pages/instructor/InstructorDashboardPage'))
const CourseStudioPage = lazy(() => import('./pages/instructor/CourseStudioPage'))
const GradingPage = lazy(() => import('./pages/instructor/GradingPage'))
const ProgressPage = lazy(() => import('./pages/instructor/ProgressPage'))
const StudentDashboardPage = lazy(() => import('./pages/student/StudentDashboardPage'))
const MyCoursesPage = lazy(() => import('./pages/student/MyCoursesPage'))
const CoursePlayerPage = lazy(() => import('./pages/student/CoursePlayerPage'))
const ExamPage = lazy(() => import('./pages/student/ExamPage'))
const StudentCertificatesPage = lazy(() => import('./pages/student/StudentCertificatesPage'))

function Inicio() {
  const { usuario, listo } = useAuth()
  if (!listo) return <PantallaCarga />
  return <Navigate to={usuario ? destinoDe(usuario) : '/login'} replace />
}

function NoEncontrada() {
  const { usuario } = useAuth()
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-canvas px-6 text-center">
      <span className="flex h-16 w-16 items-center justify-center rounded-2xl bg-primary-soft text-primary"><Compass className="h-8 w-8" /></span>
      <h1 className="mt-5 text-3xl font-extrabold">Esta ruta no existe</h1>
      <p className="mt-2 max-w-md text-sm text-ink-muted">El enlace puede estar incompleto o la página se movió. Vuelve al inicio de tu campus.</p>
      <Link to={usuario ? destinoDe(usuario) : '/login'} className="mt-6 rounded-xl bg-primary px-6 py-3 text-sm font-bold text-white hover:bg-primary-hover">Ir al inicio</Link>
    </div>
  )
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Inicio />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/recuperar-password/confirmar" element={<LoginPage confirmar />} />
      <Route path="/verificar" element={<VerifyCertificatePage />} />
      <Route path="/verificar/:codigo" element={<VerifyCertificatePage />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/cambiar-password" element={<ChangePasswordPage />} />
        <Route path="/cambiar-password-obligatorio" element={<ChangePasswordPage />} />
      </Route>

      <Route element={<ProtectedRoute roles={['ROLE_ADMIN']} />}>
        <Route element={<AppLayout />}>
          <Route path="/admin" element={<AdminDashboardPage />} />
          <Route path="/admin/usuarios" element={<UsersPage />} />
          <Route path="/admin/cursos" element={<CoursesPage />} />
          <Route path="/admin/constancias" element={<CertificatesPage />} />
          <Route path="/admin/reportes" element={<ReportsPage />} />
          <Route path="/admin/auditoria" element={<AuditPage />} />
          <Route path="/admin/bitacora" element={<Navigate to="/admin/auditoria" replace />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute roles={['ROLE_INSTRUCTOR']} />}>
        <Route element={<AppLayout />}>
          <Route path="/instructor" element={<InstructorDashboardPage />} />
          <Route path="/instructor/cursos" element={<CourseStudioPage />} />
          <Route path="/instructor/calificaciones" element={<GradingPage />} />
          <Route path="/instructor/calificacion" element={<Navigate to="/instructor/calificaciones" replace />} />
          <Route path="/instructor/progreso" element={<ProgressPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute roles={['ROLE_TECNICO', 'ROLE_RECEPCIONISTA']} />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<StudentDashboardPage />} />
          <Route path="/cursos" element={<MyCoursesPage />} />
          <Route path="/aula/cursos/:id" element={<CoursePlayerPage />} />
          <Route path="/aula/evaluaciones/:id" element={<ExamPage />} />
          <Route path="/certificados" element={<StudentCertificatesPage />} />
        </Route>
      </Route>
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/biblioteca" element={<LibraryPage />} />
          <Route path="/aula/biblioteca" element={<Navigate to="/biblioteca" replace />} />
        </Route>
      </Route>

      <Route path="*" element={<NoEncontrada />} />
    </Routes>
  )
}

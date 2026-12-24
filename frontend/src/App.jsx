import { Navigate, Route, Routes } from 'react-router-dom';
import MainLayout from './layouts/MainLayout';
import ProtectedRoute from './components/ProtectedRoute';
import HomePage from './pages/HomePage';
import LoginPage from './pages/LoginPage';
import SignupPage from './pages/SignupPage';
import LiveDashboardPage from './pages/LiveDashboardPage';
import MatchCentrePage from './pages/MatchCentrePage';
import CommentaryPage from './pages/CommentaryPage';
import MatchStatsPage from './pages/MatchStatsPage';
import PredictionsPage from './pages/PredictionsPage';
import LeaderboardPage from './pages/LeaderboardPage';
import FanChatPage from './pages/FanChatPage';
import AskMatchPage from './pages/AskMatchPage';
import ProfilePage from './pages/ProfilePage';
import AdminDashboardPage from './pages/AdminDashboardPage';
import MatchManagementPage from './pages/MatchManagementPage';
import InningsSummaryPage from './pages/InningsSummaryPage';

export default function App() {
  return (
    <Routes>
      <Route element={<MainLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />

        <Route path="/live" element={<LiveDashboardPage matchId="demo" />} />
        <Route path="/scorecard" element={<Navigate to="/match/demo" replace />} />
        <Route path="/match/:id" element={<MatchCentrePage />} />
        <Route path="/match/:id/commentary" element={<CommentaryPage />} />
        <Route path="/match/:id/stats" element={<MatchStatsPage />} />
        <Route path="/match/:id/summary" element={<InningsSummaryPage />} />
        <Route path="/predictions" element={<PredictionsPage matchId="demo" />} />
        <Route path="/leaderboard" element={<LeaderboardPage matchId="demo" />} />
        <Route path="/chat" element={<FanChatPage matchId="demo" />} />
        <Route path="/ask-ai" element={<AskMatchPage matchId="demo" />} />

        <Route
          path="/profile"
          element={
            <ProtectedRoute>
              <ProfilePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin"
          element={
            <ProtectedRoute requireAdmin>
              <AdminDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/matches"
          element={
            <ProtectedRoute requireAdmin>
              <MatchManagementPage />
            </ProtectedRoute>
          }
        />

        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

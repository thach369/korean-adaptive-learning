import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './auth/ProtectedRoute'
import AppLayout from './components/AppLayout'
import DashboardPage from './pages/DashboardPage'
import CourseChapterPage from './pages/CourseChapterPage'
import CourseChaptersPage from './pages/CourseChaptersPage'
import CourseLevelsPage from './pages/CourseLevelsPage'
import CoursesPage from './pages/CoursesPage'
import ErrorNotebookPage from './pages/ErrorNotebookPage'
import LearningGoalPage from './pages/LearningGoalPage'
import LessonPage from './pages/LessonPage'
import LoginPage from './pages/LoginPage'
import NotFoundPage from './pages/NotFoundPage'
import ProfilePage from './pages/ProfilePage'
import PracticeHubPage from './pages/PracticeHubPage'
import PracticeSessionPage from './pages/PracticeSessionPage'
import PricingPage from './pages/PricingPage'
import RoadmapPage from './pages/RoadmapPage'
import RoadmapDayPage from './pages/RoadmapDayPage'
import RecommendationPage from './pages/RecommendationPage'
import RegisterPage from './pages/RegisterPage'
import SmartReviewPage from './pages/SmartReviewPage'
import WritingCorrectionPage from './pages/WritingCorrectionPage'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="roadmap" element={<RoadmapPage />} />
          <Route path="roadmap/days/:dayNumber" element={<RoadmapDayPage />} />
          <Route path="courses" element={<CoursesPage />} />
          <Route path="courses/topik-i" element={<CourseLevelsPage />} />
          <Route path="courses/topik-i/level-1" element={<CourseChaptersPage />} />
          <Route path="courses/topik-i/level-1/chapters/:chapterNumber" element={<CourseChapterPage />} />
          <Route path="practice" element={<PracticeHubPage />} />
          <Route path="practice/session" element={<PracticeSessionPage />} />
          <Route path="pricing" element={<PricingPage />} />
          <Route path="lessons/:lessonId" element={<LessonPage />} />
          <Route path="goals" element={<LearningGoalPage />} />
          <Route path="writing" element={<WritingCorrectionPage />} />
          <Route path="errors" element={<ErrorNotebookPage />} />
          <Route path="recommendations" element={<RecommendationPage />} />
          <Route path="reviews" element={<SmartReviewPage />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  )
}

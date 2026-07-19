import { Outlet } from 'react-router-dom'
import { LearningProvider } from '../learning/LearningContext'
import BottomNavigation from './BottomNavigation'
import LevelSelectionModal from './LevelSelectionModal'
import Navbar from './Navbar'
import Sidebar from './Sidebar'

export default function AppLayout() {
  return (
    <LearningProvider>
    <div className="min-h-screen bg-canvas">
      <Sidebar />
      <div className="lg:pl-64">
        <Navbar />
        <main className="mx-auto max-w-7xl p-4 pb-24 sm:p-7 sm:pb-24 lg:p-8">
          <Outlet />
        </main>
      </div>
      <BottomNavigation />
      <LevelSelectionModal />
    </div>
    </LearningProvider>
  )
}

import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import { ThemeProvider } from './contexts/ThemeContext';
import { AuthProvider } from './contexts/AuthContext';
import { ReadingProvider } from './contexts/ReadingContext';

import HomePage from './pages/HomePage';
import BrowsePage from './pages/BrowsePage';
import BookDetailPage from './pages/BookDetailPage';
import ReadingPage from './pages/ReadingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ProfilePage from './pages/ProfilePage';
import BookshelfPage from './pages/BookshelfPage';
import RankingPage from './pages/RankingPage';

import './styles/global.css';

function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <ReadingProvider>
          <Router>
            <div className="app">
              <Routes>
                <Route path="/" element={<HomePage />} />
                <Route path="/browse" element={<BrowsePage />} />
                <Route path="/book/:id" element={<BookDetailPage />} />
                <Route path="/read/:bookId/:chapterId" element={<ReadingPage />} />
                <Route path="/login" element={<LoginPage />} />
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/profile" element={<ProfilePage />} />
                <Route path="/bookshelf" element={<BookshelfPage />} />
                <Route path="/ranking" element={<RankingPage />} />
              </Routes>
            </div>
          </Router>
        </ReadingProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}

export default App;

import { useEffect, useState, useRef } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { chapterService } from '../api/chapterService';
import { bookService } from '../api/bookService';
import { useReading } from '../contexts/ReadingContext';
import { useTheme } from '../contexts/ThemeContext';
import Loading from '../components/common/Loading';
import './ReadingPage.css';

function ReadingPage() {
  const { bookId, chapterId } = useParams();
  const navigate = useNavigate();
  const { settings, updateSettings, saveProgress } = useReading();
  const { theme, setThemeMode } = useTheme();
  
  const [book, setBook] = useState(null);
  const [chapter, setChapter] = useState(null);
  const [chapters, setChapters] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showSettings, setShowSettings] = useState(false);
  const [showChapters, setShowChapters] = useState(false);
  
  const contentRef = useRef(null);

  useEffect(() => {
    const fetchData = async () => {
      try {
        setLoading(true);
        const [bookRes, chapterRes, chaptersRes] = await Promise.all([
          bookService.getBookById(bookId),
          chapterService.getChapterById(chapterId),
          chapterService.getChaptersByBook(bookId)
        ]);

        setBook(bookRes.result || bookRes);
        setChapter(chapterRes.result || chapterRes);
        setChapters(chaptersRes.result?.content || chaptersRes.result || []);
      } catch (err) {
        console.error('Error fetching chapter:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [bookId, chapterId]);

  useEffect(() => {
    // Save reading progress
    if (chapter) {
      saveProgress(bookId, chapterId);
    }
  }, [bookId, chapterId, chapter, saveProgress]);

  const currentIndex = chapters.findIndex(c => c.id === chapterId);
  const prevChapter = currentIndex > 0 ? chapters[currentIndex - 1] : null;
  const nextChapter = currentIndex < chapters.length - 1 ? chapters[currentIndex + 1] : null;

  const handlePrevChapter = () => {
    if (prevChapter) {
      navigate(`/read/${bookId}/${prevChapter.id}`);
    }
  };

  const handleNextChapter = () => {
    if (nextChapter) {
      navigate(`/read/${bookId}/${nextChapter.id}`);
    }
  };

  const handleChapterSelect = (selectedId) => {
    navigate(`/read/${bookId}/${selectedId}`);
    setShowChapters(false);
  };

  if (loading) {
    return <Loading fullScreen text="Đang tải chương..." />;
  }

  if (!chapter) {
    return (
      <div className="reading-page">
        <div className="reading-error">
          <h2>Không tìm thấy chương</h2>
          <Link to={`/book/${bookId}`} className="btn btn-primary">
            Quay lại truyện
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div 
      className="reading-page"
      style={{
        '--reading-font-size': `${settings.fontSize}px`,
        '--reading-line-height': settings.lineHeight,
        '--reading-max-width': `${settings.maxWidth}px`,
      }}
    >
      {/* Reading Header */}
      <header className="reading-header">
        <div className="reading-header-content">
          <Link to={`/book/${bookId}`} className="back-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M19 12H5M12 19l-7-7 7-7"/>
            </svg>
            <span className="book-name">{book?.title}</span>
          </Link>

          <div className="reading-controls">
            <button 
              className="control-btn"
              onClick={() => setShowChapters(!showChapters)}
              title="Danh sách chương"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                <path d="M4 6h16M4 12h16M4 18h16"/>
              </svg>
            </button>
            <button 
              className="control-btn"
              onClick={() => setShowSettings(!showSettings)}
              title="Cài đặt"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                <circle cx="12" cy="12" r="3"/>
                <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/>
              </svg>
            </button>
          </div>
        </div>
      </header>

      {/* Settings Panel */}
      {showSettings && (
        <div className="settings-panel slide-up">
          <div className="settings-content">
            <h3>Cài đặt đọc truyện</h3>
            
            <div className="setting-item">
              <label>Cỡ chữ</label>
              <div className="setting-control">
                <button onClick={() => updateSettings({ fontSize: Math.max(14, settings.fontSize - 2) })}>A-</button>
                <span>{settings.fontSize}px</span>
                <button onClick={() => updateSettings({ fontSize: Math.min(28, settings.fontSize + 2) })}>A+</button>
              </div>
            </div>

            <div className="setting-item">
              <label>Khoảng cách dòng</label>
              <div className="setting-control">
                <button onClick={() => updateSettings({ lineHeight: Math.max(1.4, settings.lineHeight - 0.2) })}>-</button>
                <span>{settings.lineHeight.toFixed(1)}</span>
                <button onClick={() => updateSettings({ lineHeight: Math.min(2.4, settings.lineHeight + 0.2) })}>+</button>
              </div>
            </div>

            <div className="setting-item">
              <label>Độ rộng</label>
              <div className="setting-control">
                <button onClick={() => updateSettings({ maxWidth: Math.max(500, settings.maxWidth - 100) })}>-</button>
                <span>{settings.maxWidth}px</span>
                <button onClick={() => updateSettings({ maxWidth: Math.min(1000, settings.maxWidth + 100) })}>+</button>
              </div>
            </div>

            <div className="setting-item">
              <label>Giao diện</label>
              <div className="theme-options">
                <button 
                  className={`theme-btn light ${theme === 'light' ? 'active' : ''}`}
                  onClick={() => setThemeMode('light')}
                >
                  Sáng
                </button>
                <button 
                  className={`theme-btn sepia ${theme === 'sepia' ? 'active' : ''}`}
                  onClick={() => setThemeMode('sepia')}
                >
                  Sepia
                </button>
                <button 
                  className={`theme-btn dark ${theme === 'dark' ? 'active' : ''}`}
                  onClick={() => setThemeMode('dark')}
                >
                  Tối
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Chapters Panel */}
      {showChapters && (
        <div className="chapters-panel slide-up">
          <div className="chapters-panel-content">
            <h3>Danh sách chương</h3>
            <div className="chapters-list">
              {chapters.map((c) => (
                <button
                  key={c.id}
                  className={`chapter-item ${c.id === chapterId ? 'active' : ''}`}
                  onClick={() => handleChapterSelect(c.id)}
                >
                  <span className="chapter-number">Chương {c.chapterNumber}</span>
                  <span className="chapter-title">{c.title}</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Reading Content */}
      <main className="reading-content" ref={contentRef}>
        <div className="chapter-header">
          <h1>Chương {chapter.chapterNumber}: {chapter.title}</h1>
        </div>

        <article 
          className="chapter-content"
          style={{ fontFamily: settings.fontFamily === 'serif' ? 'var(--font-reading)' : 'var(--font-secondary)' }}
        >
          {chapter.content}
        </article>

        {/* Chapter Navigation */}
        <div className="chapter-navigation">
          <button 
            className="nav-btn prev"
            onClick={handlePrevChapter}
            disabled={!prevChapter}
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M19 12H5M12 19l-7-7 7-7"/>
            </svg>
            Chương trước
          </button>

          <Link to={`/book/${bookId}`} className="nav-btn home">
            Về trang truyện
          </Link>

          <button 
            className="nav-btn next"
            onClick={handleNextChapter}
            disabled={!nextChapter}
          >
            Chương sau
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M5 12h14M12 5l7 7-7 7"/>
            </svg>
          </button>
        </div>
      </main>
    </div>
  );
}

export default ReadingPage;


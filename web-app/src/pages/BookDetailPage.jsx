import { useEffect, useState } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { bookService } from '../api/bookService';
import { chapterService } from '../api/chapterService';
import { useAuth } from '../contexts/AuthContext';
import { useReading } from '../contexts/ReadingContext';
import Navbar from '../components/common/Navbar';
import Footer from '../components/common/Footer';
import ChapterList from '../components/book/ChapterList';
import Loading from '../components/common/Loading';
import './BookDetailPage.css';

function BookDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();
  const { getProgress } = useReading();
  
  const [book, setBook] = useState(null);
  const [chapters, setChapters] = useState([]);
  const [loading, setLoading] = useState(true);
  const [isInBookshelf, setIsInBookshelf] = useState(false);
  const [activeTab, setActiveTab] = useState('info');

  const readingProgress = getProgress(id);

  useEffect(() => {
    const fetchData = async () => {
      try {
        setLoading(true);
        const [bookRes, chaptersRes] = await Promise.all([
          bookService.getBookById(id),
          chapterService.getChaptersByBook(id)
        ]);

        setBook(bookRes.result || bookRes);
        setChapters(chaptersRes.result?.content || chaptersRes.result || []);
      } catch (err) {
        console.error('Error fetching book:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [id]);

  const handleStartReading = () => {
    if (readingProgress?.chapterId) {
      navigate(`/read/${id}/${readingProgress.chapterId}`);
    } else if (chapters.length > 0) {
      navigate(`/read/${id}/${chapters[0].id}`);
    }
  };

  const handleAddToBookshelf = async () => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    try {
      if (isInBookshelf) {
        await bookService.removeFromBookshelf(id);
        setIsInBookshelf(false);
      } else {
        await bookService.addToBookshelf(id);
        setIsInBookshelf(true);
      }
    } catch (err) {
      console.error('Error updating bookshelf:', err);
    }
  };

  if (loading) {
    return (
      <div className="book-detail-page">
        <Navbar />
        <Loading fullScreen text="Đang tải..." />
      </div>
    );
  }

  if (!book) {
    return (
      <div className="book-detail-page">
        <Navbar />
        <div className="container">
          <div className="not-found">
            <h2>Không tìm thấy truyện</h2>
            <Link to="/browse" className="btn btn-primary">
              Quay lại danh sách
            </Link>
          </div>
        </div>
        <Footer />
      </div>
    );
  }

  return (
    <div className="book-detail-page">
      <Navbar />

      {/* Book Header */}
      <section className="book-header">
        <div className="container">
          <div className="book-header-content">
            <div className="book-cover-large">
              <img 
                src={book.coverImage || '/placeholder-book.svg'} 
                alt={book.title}
              />
            </div>

            <div className="book-header-info">
              <h1 className="book-title">{book.title}</h1>
              <p className="book-author">
                Tác giả: <strong>{book.author}</strong>
              </p>

              <div className="book-stats">
                <div className="stat">
                  <span className="stat-value">{book.chapterCount || chapters.length}</span>
                  <span className="stat-label">Chương</span>
                </div>
                <div className="stat">
                  <span className="stat-value">{book.viewCount?.toLocaleString() || 0}</span>
                  <span className="stat-label">Lượt đọc</span>
                </div>
                <div className="stat">
                  <span className="stat-value">
                    {book.rating ? book.rating.toFixed(1) : 'N/A'}
                  </span>
                  <span className="stat-label">Đánh giá</span>
                </div>
              </div>

              <div className="book-genres">
                {book.genres?.map((genre, index) => (
                  <Link 
                    key={index} 
                    to={`/browse?genre=${genre.toLowerCase().replace(' ', '-')}`}
                    className="tag tag-primary"
                  >
                    {genre}
                  </Link>
                ))}
                <span className={`badge ${book.status === 'COMPLETED' ? 'badge-success' : 'badge-warning'}`}>
                  {book.status === 'COMPLETED' ? 'Hoàn thành' : 'Đang ra'}
                </span>
              </div>

              <div className="book-actions">
                <button 
                  className="btn btn-primary btn-lg"
                  onClick={handleStartReading}
                  disabled={chapters.length === 0}
                >
                  {readingProgress ? 'Đọc tiếp' : 'Bắt đầu đọc'}
                </button>
                <button 
                  className={`btn btn-secondary btn-lg ${isInBookshelf ? 'active' : ''}`}
                  onClick={handleAddToBookshelf}
                >
                  {isInBookshelf ? '✓ Đã lưu' : '+ Thêm vào tủ sách'}
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>

      <main className="container">
        {/* Tabs */}
        <div className="book-tabs">
          <button 
            className={`tab-btn ${activeTab === 'info' ? 'active' : ''}`}
            onClick={() => setActiveTab('info')}
          >
            Giới thiệu
          </button>
          <button 
            className={`tab-btn ${activeTab === 'chapters' ? 'active' : ''}`}
            onClick={() => setActiveTab('chapters')}
          >
            Danh sách chương ({chapters.length})
          </button>
          <button 
            className={`tab-btn ${activeTab === 'comments' ? 'active' : ''}`}
            onClick={() => setActiveTab('comments')}
          >
            Bình luận
          </button>
        </div>

        {/* Tab Content */}
        <div className="book-tab-content">
          {activeTab === 'info' && (
            <div className="book-description fade-in">
              <h3>Nội dung truyện</h3>
              <div className="description-text">
                {book.description || 'Chưa có mô tả cho truyện này.'}
              </div>
            </div>
          )}

          {activeTab === 'chapters' && (
            <div className="fade-in">
              <ChapterList 
                chapters={chapters} 
                bookId={id}
                showAll={true}
              />
            </div>
          )}

          {activeTab === 'comments' && (
            <div className="comments-section fade-in">
              <p className="text-center text-muted">
                Tính năng bình luận đang được phát triển.
              </p>
            </div>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
}

export default BookDetailPage;


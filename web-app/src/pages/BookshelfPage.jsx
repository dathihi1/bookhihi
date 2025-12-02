import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { profileService } from '../api/profileService';
import Navbar from '../components/common/Navbar';
import Footer from '../components/common/Footer';
import BookList from '../components/book/BookList';
import Pagination from '../components/common/Pagination';
import './BookshelfPage.css';

function BookshelfPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { isAuthenticated } = useAuth();
  
  const [books, setBooks] = useState([]);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [totalPages, setTotalPages] = useState(0);

  const activeTab = searchParams.get('tab') || 'bookshelf';
  const currentPage = parseInt(searchParams.get('page') || '1');

  useEffect(() => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }

    const fetchData = async () => {
      try {
        setLoading(true);
        
        if (activeTab === 'bookshelf') {
          const response = await profileService.getBookshelf(currentPage - 1, 20);
          const data = response.result || response;
          setBooks(data.content || []);
          setTotalPages(data.totalPages || 1);
        } else {
          const response = await profileService.getReadingHistory(currentPage - 1, 20);
          const data = response.result || response;
          setHistory(data.content || []);
          setTotalPages(data.totalPages || 1);
        }
      } catch (err) {
        console.error('Error fetching data:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [isAuthenticated, navigate, activeTab, currentPage]);

  const handleTabChange = (tab) => {
    setSearchParams({ tab, page: '1' });
  };

  const handlePageChange = (page) => {
    setSearchParams({ tab: activeTab, page: page.toString() });
  };

  return (
    <div className="bookshelf-page">
      <Navbar />

      <main className="container">
        <div className="bookshelf-header">
          <h1>Tủ sách của tôi</h1>
        </div>

        <div className="bookshelf-tabs">
          <button
            className={`tab-btn ${activeTab === 'bookshelf' ? 'active' : ''}`}
            onClick={() => handleTabChange('bookshelf')}
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
              <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
            </svg>
            Đã lưu
          </button>
          <button
            className={`tab-btn ${activeTab === 'history' ? 'active' : ''}`}
            onClick={() => handleTabChange('history')}
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <circle cx="12" cy="12" r="10" />
              <polyline points="12 6 12 12 16 14" />
            </svg>
            Lịch sử đọc
          </button>
        </div>

        <div className="bookshelf-content">
          {activeTab === 'bookshelf' ? (
            <>
              <BookList
                books={books}
                loading={loading}
                columns={5}
                emptyMessage="Bạn chưa lưu truyện nào. Hãy khám phá và thêm truyện yêu thích!"
              />
              {totalPages > 1 && (
                <Pagination
                  currentPage={currentPage}
                  totalPages={totalPages}
                  onPageChange={handlePageChange}
                />
              )}
            </>
          ) : (
            <>
              {loading ? (
                <div className="history-skeleton">
                  {[...Array(5)].map((_, i) => (
                    <div key={i} className="skeleton history-item-skeleton"></div>
                  ))}
                </div>
              ) : history.length === 0 ? (
                <div className="empty-state">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5">
                    <circle cx="12" cy="12" r="10" />
                    <polyline points="12 6 12 12 16 14" />
                  </svg>
                  <p>Chưa có lịch sử đọc truyện.</p>
                </div>
              ) : (
                <div className="history-list">
                  {history.map((item) => (
                    <div
                      key={item.id}
                      className="history-item"
                      onClick={() => navigate(`/read/${item.bookId}/${item.chapterId}`)}
                    >
                      <img
                        src={item.book?.coverImage || '/placeholder-book.svg'}
                        alt={item.book?.title}
                        className="history-cover"
                      />
                      <div className="history-info">
                        <h3>{item.book?.title}</h3>
                        <p>Chương {item.chapterNumber}: {item.chapterTitle}</p>
                        <span className="history-date">
                          {new Date(item.lastReadAt).toLocaleDateString('vi-VN')}
                        </span>
                      </div>
                      <button className="btn btn-primary btn-sm">
                        Đọc tiếp
                      </button>
                    </div>
                  ))}
                </div>
              )}
              {totalPages > 1 && (
                <Pagination
                  currentPage={currentPage}
                  totalPages={totalPages}
                  onPageChange={handlePageChange}
                />
              )}
            </>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
}

export default BookshelfPage;


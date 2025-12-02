import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { bookService } from '../api/bookService';
import Navbar from '../components/common/Navbar';
import Footer from '../components/common/Footer';
import BookList from '../components/book/BookList';
import './HomePage.css';

function HomePage() {
  const [featuredBooks, setFeaturedBooks] = useState([]);
  const [latestBooks, setLatestBooks] = useState([]);
  const [popularBooks, setPopularBooks] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchData = async () => {
      try {
        setLoading(true);
        const [featured, latest, popular] = await Promise.all([
          bookService.getFeaturedBooks().catch(() => ({ result: [] })),
          bookService.getLatestBooks(10).catch(() => ({ result: { content: [] } })),
          bookService.getPopularBooks(10).catch(() => ({ result: { content: [] } }))
        ]);

        setFeaturedBooks(featured.result || []);
        setLatestBooks(latest.result?.content || latest.result || []);
        setPopularBooks(popular.result?.content || popular.result || []);
      } catch (err) {
        console.error('Error fetching books:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, []);

  return (
    <div className="home-page">
      <Navbar />

      {/* Hero Section */}
      <section className="hero-section">
        <div className="hero-bg"></div>
        <div className="container hero-content">
          <div className="hero-text fade-in">
            <h1>Khám phá thế giới truyện</h1>
            <p>
              Hàng ngàn bộ truyện hay đang chờ bạn. Đọc miễn phí, mọi lúc mọi nơi.
            </p>
            <div className="hero-actions">
              <Link to="/browse" className="btn btn-primary btn-lg">
                Khám phá ngay
              </Link>
              <Link to="/ranking" className="btn btn-secondary btn-lg">
                Xem xếp hạng
              </Link>
            </div>
          </div>
          <div className="hero-illustration fade-in">
            <div className="floating-books">
              <span className="book-emoji">📖</span>
              <span className="book-emoji">📚</span>
              <span className="book-emoji">📕</span>
            </div>
          </div>
        </div>
      </section>

      <main className="container">
        {/* Popular Books */}
        <section className="books-section slide-up">
          <div className="section-header">
            <h2>🔥 Truyện Hot</h2>
            <Link to="/ranking" className="view-all">
              Xem tất cả →
            </Link>
          </div>
          <BookList 
            books={popularBooks} 
            loading={loading} 
            columns={5}
            showRank={true}
          />
        </section>

        {/* Latest Books */}
        <section className="books-section slide-up">
          <div className="section-header">
            <h2>📝 Mới cập nhật</h2>
            <Link to="/browse?sort=latest" className="view-all">
              Xem tất cả →
            </Link>
          </div>
          <BookList 
            books={latestBooks} 
            loading={loading} 
            columns={5}
          />
        </section>

        {/* Genres Section */}
        <section className="genres-section slide-up">
          <div className="section-header">
            <h2>📚 Thể loại phổ biến</h2>
            <Link to="/browse" className="view-all">
              Tất cả thể loại →
            </Link>
          </div>
          <div className="genres-grid">
            <Link to="/browse?genre=tien-hiep" className="genre-card">
              <span className="genre-icon">⚔️</span>
              <span className="genre-name">Tiên Hiệp</span>
            </Link>
            <Link to="/browse?genre=kiem-hiep" className="genre-card">
              <span className="genre-icon">🗡️</span>
              <span className="genre-name">Kiếm Hiệp</span>
            </Link>
            <Link to="/browse?genre=ngon-tinh" className="genre-card">
              <span className="genre-icon">💕</span>
              <span className="genre-name">Ngôn Tình</span>
            </Link>
            <Link to="/browse?genre=do-thi" className="genre-card">
              <span className="genre-icon">🏙️</span>
              <span className="genre-name">Đô Thị</span>
            </Link>
            <Link to="/browse?genre=huyen-huyen" className="genre-card">
              <span className="genre-icon">🌀</span>
              <span className="genre-name">Huyền Huyễn</span>
            </Link>
            <Link to="/browse?genre=khoa-huyen" className="genre-card">
              <span className="genre-icon">🚀</span>
              <span className="genre-name">Khoa Huyễn</span>
            </Link>
            <Link to="/browse?genre=lich-su" className="genre-card">
              <span className="genre-icon">📜</span>
              <span className="genre-name">Lịch Sử</span>
            </Link>
            <Link to="/browse?genre=dam-my" className="genre-card">
              <span className="genre-icon">🌈</span>
              <span className="genre-name">Đam Mỹ</span>
            </Link>
          </div>
        </section>

        {/* Featured / Completed */}
        {featuredBooks.length > 0 && (
          <section className="books-section slide-up">
            <div className="section-header">
              <h2>✨ Truyện đề cử</h2>
              <Link to="/browse?featured=true" className="view-all">
                Xem tất cả →
              </Link>
            </div>
            <BookList 
              books={featuredBooks.slice(0, 5)} 
              loading={loading} 
              columns={5}
            />
          </section>
        )}
      </main>

      <Footer />
    </div>
  );
}

export default HomePage;

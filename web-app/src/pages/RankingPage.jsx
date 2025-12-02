import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { bookService } from '../api/bookService';
import Navbar from '../components/common/Navbar';
import Footer from '../components/common/Footer';
import BookList from '../components/book/BookList';
import './RankingPage.css';

const RANKING_TYPES = [
  { id: 'views', name: 'Lượt đọc', icon: '👁️' },
  { id: 'rating', name: 'Đánh giá', icon: '⭐' },
  { id: 'newest', name: 'Mới nhất', icon: '🆕' },
  { id: 'chapters', name: 'Nhiều chương', icon: '📚' },
];

const TIME_PERIODS = [
  { id: 'day', name: 'Hôm nay' },
  { id: 'week', name: 'Tuần này' },
  { id: 'month', name: 'Tháng này' },
  { id: 'all', name: 'Tất cả' },
];

function RankingPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [books, setBooks] = useState([]);
  const [loading, setLoading] = useState(true);

  const rankingType = searchParams.get('type') || 'views';
  const period = searchParams.get('period') || 'week';

  useEffect(() => {
    const fetchRanking = async () => {
      try {
        setLoading(true);
        const response = await bookService.getRanking(rankingType, period, 50);
        setBooks(response.result?.content || response.result || []);
      } catch (err) {
        console.error('Error fetching ranking:', err);
        setBooks([]);
      } finally {
        setLoading(false);
      }
    };

    fetchRanking();
  }, [rankingType, period]);

  const handleTypeChange = (type) => {
    setSearchParams({ type, period });
  };

  const handlePeriodChange = (newPeriod) => {
    setSearchParams({ type: rankingType, period: newPeriod });
  };

  const getCurrentType = () => RANKING_TYPES.find(t => t.id === rankingType);

  return (
    <div className="ranking-page">
      <Navbar />

      <main className="container">
        <div className="ranking-header">
          <h1>
            <span className="ranking-icon">{getCurrentType()?.icon}</span>
            Bảng xếp hạng {getCurrentType()?.name?.toLowerCase()}
          </h1>
        </div>

        <div className="ranking-content">
          {/* Sidebar */}
          <aside className="ranking-sidebar">
            <div className="sidebar-section">
              <h3>Loại xếp hạng</h3>
              <div className="ranking-types">
                {RANKING_TYPES.map((type) => (
                  <button
                    key={type.id}
                    className={`type-btn ${rankingType === type.id ? 'active' : ''}`}
                    onClick={() => handleTypeChange(type.id)}
                  >
                    <span className="type-icon">{type.icon}</span>
                    <span className="type-name">{type.name}</span>
                  </button>
                ))}
              </div>
            </div>

            <div className="sidebar-section">
              <h3>Thời gian</h3>
              <div className="time-periods">
                {TIME_PERIODS.map((p) => (
                  <button
                    key={p.id}
                    className={`period-btn ${period === p.id ? 'active' : ''}`}
                    onClick={() => handlePeriodChange(p.id)}
                  >
                    {p.name}
                  </button>
                ))}
              </div>
            </div>
          </aside>

          {/* Main Content */}
          <div className="ranking-main">
            {/* Top 3 */}
            {books.length >= 3 && !loading && (
              <div className="top-three">
                {/* Second Place */}
                <div className="top-item second">
                  <div className="rank-badge">2</div>
                  <img src={books[1]?.coverImage || '/placeholder-book.svg'} alt={books[1]?.title} />
                  <h3>{books[1]?.title}</h3>
                  <p>{books[1]?.author}</p>
                </div>

                {/* First Place */}
                <div className="top-item first">
                  <div className="crown">👑</div>
                  <div className="rank-badge">1</div>
                  <img src={books[0]?.coverImage || '/placeholder-book.svg'} alt={books[0]?.title} />
                  <h3>{books[0]?.title}</h3>
                  <p>{books[0]?.author}</p>
                </div>

                {/* Third Place */}
                <div className="top-item third">
                  <div className="rank-badge">3</div>
                  <img src={books[2]?.coverImage || '/placeholder-book.svg'} alt={books[2]?.title} />
                  <h3>{books[2]?.title}</h3>
                  <p>{books[2]?.author}</p>
                </div>
              </div>
            )}

            {/* Rest of the ranking */}
            <div className="ranking-list">
              <BookList
                books={books.slice(3)}
                loading={loading}
                columns={5}
                showRank={true}
                emptyMessage="Chưa có dữ liệu xếp hạng."
              />
            </div>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
}

export default RankingPage;


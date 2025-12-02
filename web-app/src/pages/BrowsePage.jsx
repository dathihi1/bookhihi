import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { bookService } from '../api/bookService';
import Navbar from '../components/common/Navbar';
import Footer from '../components/common/Footer';
import BookList from '../components/book/BookList';
import Pagination from '../components/common/Pagination';
import './BrowsePage.css';

const GENRES = [
  { id: 'all', name: 'Tất cả' },
  { id: 'tien-hiep', name: 'Tiên Hiệp' },
  { id: 'kiem-hiep', name: 'Kiếm Hiệp' },
  { id: 'ngon-tinh', name: 'Ngôn Tình' },
  { id: 'do-thi', name: 'Đô Thị' },
  { id: 'huyen-huyen', name: 'Huyền Huyễn' },
  { id: 'khoa-huyen', name: 'Khoa Huyễn' },
  { id: 'lich-su', name: 'Lịch Sử' },
  { id: 'dam-my', name: 'Đam Mỹ' },
  { id: 'xuyen-khong', name: 'Xuyên Không' },
  { id: 'trong-sinh', name: 'Trọng Sinh' },
];

const STATUS_OPTIONS = [
  { id: 'all', name: 'Tất cả' },
  { id: 'ongoing', name: 'Đang ra' },
  { id: 'completed', name: 'Hoàn thành' },
];

const SORT_OPTIONS = [
  { id: 'latest', name: 'Mới cập nhật' },
  { id: 'popular', name: 'Phổ biến nhất' },
  { id: 'rating', name: 'Đánh giá cao' },
  { id: 'chapters', name: 'Nhiều chương' },
];

function BrowsePage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [books, setBooks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [totalPages, setTotalPages] = useState(0);

  const currentGenre = searchParams.get('genre') || 'all';
  const currentStatus = searchParams.get('status') || 'all';
  const currentSort = searchParams.get('sort') || 'latest';
  const currentPage = parseInt(searchParams.get('page') || '1');
  const searchQuery = searchParams.get('q') || '';

  useEffect(() => {
    const fetchBooks = async () => {
      try {
        setLoading(true);
        
        const params = {
          page: currentPage - 1,
          size: 20,
          sort: getSortParam(currentSort),
        };

        if (currentGenre !== 'all') params.genre = currentGenre;
        if (currentStatus !== 'all') params.status = currentStatus.toUpperCase();
        if (searchQuery) params.search = searchQuery;

        const response = await bookService.getBooks(params);
        const data = response.result || response;
        
        setBooks(data.content || []);
        setTotalPages(data.totalPages || 1);
      } catch (err) {
        console.error('Error fetching books:', err);
        setBooks([]);
      } finally {
        setLoading(false);
      }
    };

    fetchBooks();
  }, [currentGenre, currentStatus, currentSort, currentPage, searchQuery]);

  const getSortParam = (sort) => {
    switch (sort) {
      case 'popular': return 'viewCount,desc';
      case 'rating': return 'rating,desc';
      case 'chapters': return 'chapterCount,desc';
      default: return 'updatedAt,desc';
    }
  };

  const updateFilter = (key, value) => {
    const newParams = new URLSearchParams(searchParams);
    if (value === 'all' || !value) {
      newParams.delete(key);
    } else {
      newParams.set(key, value);
    }
    newParams.delete('page');
    setSearchParams(newParams);
  };

  const handlePageChange = (page) => {
    const newParams = new URLSearchParams(searchParams);
    newParams.set('page', page.toString());
    setSearchParams(newParams);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div className="browse-page">
      <Navbar />

      <main className="container">
        <div className="browse-header">
          <h1>
            {searchQuery 
              ? `Kết quả tìm kiếm: "${searchQuery}"` 
              : 'Khám phá truyện'}
          </h1>
        </div>

        <div className="browse-content">
          {/* Filters Sidebar */}
          <aside className="filters-sidebar">
            <div className="filter-section">
              <h3>Thể loại</h3>
              <div className="filter-options">
                {GENRES.map((genre) => (
                  <button
                    key={genre.id}
                    className={`filter-btn ${currentGenre === genre.id ? 'active' : ''}`}
                    onClick={() => updateFilter('genre', genre.id)}
                  >
                    {genre.name}
                  </button>
                ))}
              </div>
            </div>

            <div className="filter-section">
              <h3>Trạng thái</h3>
              <div className="filter-options">
                {STATUS_OPTIONS.map((status) => (
                  <button
                    key={status.id}
                    className={`filter-btn ${currentStatus === status.id ? 'active' : ''}`}
                    onClick={() => updateFilter('status', status.id)}
                  >
                    {status.name}
                  </button>
                ))}
              </div>
            </div>
          </aside>

          {/* Books Grid */}
          <div className="books-content">
            <div className="books-toolbar">
              <span className="results-count">
                {loading ? 'Đang tải...' : `Tìm thấy ${books.length} truyện`}
              </span>
              <div className="sort-dropdown">
                <label>Sắp xếp:</label>
                <select
                  value={currentSort}
                  onChange={(e) => updateFilter('sort', e.target.value)}
                >
                  {SORT_OPTIONS.map((option) => (
                    <option key={option.id} value={option.id}>
                      {option.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <BookList 
              books={books} 
              loading={loading} 
              columns={4}
              emptyMessage="Không tìm thấy truyện phù hợp."
            />

            {totalPages > 1 && (
              <Pagination
                currentPage={currentPage}
                totalPages={totalPages}
                onPageChange={handlePageChange}
              />
            )}
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
}

export default BrowsePage;


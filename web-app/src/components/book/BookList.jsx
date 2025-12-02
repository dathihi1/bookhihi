import BookCard from './BookCard';
import { BookCardSkeleton } from '../common/Loading';
import './BookList.css';

function BookList({ 
  books = [], 
  loading = false, 
  showRank = false,
  columns = 5,
  emptyMessage = 'Không có truyện nào.'
}) {
  if (loading) {
    return (
      <div className={`book-grid columns-${columns}`}>
        {[...Array(columns * 2)].map((_, i) => (
          <BookCardSkeleton key={i} />
        ))}
      </div>
    );
  }

  if (books.length === 0) {
    return (
      <div className="book-list-empty">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5">
          <path d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" />
        </svg>
        <p>{emptyMessage}</p>
      </div>
    );
  }

  return (
    <div className={`book-grid columns-${columns}`}>
      {books.map((book, index) => (
        <BookCard 
          key={book.id} 
          book={book}
          showRank={showRank}
          rank={index + 1}
        />
      ))}
    </div>
  );
}

export default BookList;


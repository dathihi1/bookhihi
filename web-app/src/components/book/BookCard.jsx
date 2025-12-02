import { Link } from 'react-router-dom';
import './BookCard.css';

function BookCard({ book, showRank = false, rank = 0 }) {
  const {
    id,
    title,
    author,
    coverImage,
    genres = [],
    status,
    rating,
    chapterCount,
    viewCount
  } = book;

  const formatNumber = (num) => {
    if (num >= 1000000) return (num / 1000000).toFixed(1) + 'M';
    if (num >= 1000) return (num / 1000).toFixed(1) + 'K';
    return num;
  };

  return (
    <Link to={`/book/${id}`} className="book-card">
      {showRank && (
        <div className={`book-rank rank-${rank}`}>
          {rank}
        </div>
      )}
      
      <div className="book-cover">
        <img 
          src={coverImage || '/placeholder-book.svg'} 
          alt={title}
          loading="lazy"
        />
        {status && (
          <span className={`book-status ${status.toLowerCase()}`}>
            {status === 'COMPLETED' ? 'Hoàn thành' : 
             status === 'ONGOING' ? 'Đang ra' : status}
          </span>
        )}
      </div>

      <div className="book-info">
        <h3 className="book-title" title={title}>
          {title}
        </h3>
        <p className="book-author">{author}</p>
        
        <div className="book-meta">
          {rating > 0 && (
            <span className="book-rating">
              <svg viewBox="0 0 24 24" fill="currentColor">
                <path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"/>
              </svg>
              {rating.toFixed(1)}
            </span>
          )}
          {chapterCount > 0 && (
            <span className="book-chapters">{chapterCount} chương</span>
          )}
        </div>

        {genres.length > 0 && (
          <div className="book-genres">
            {genres.slice(0, 2).map((genre, index) => (
              <span key={index} className="tag">{genre}</span>
            ))}
          </div>
        )}
      </div>
    </Link>
  );
}

export default BookCard;


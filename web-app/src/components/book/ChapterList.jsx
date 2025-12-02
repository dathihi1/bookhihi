import { Link } from 'react-router-dom';
import { useReading } from '../../contexts/ReadingContext';
import './ChapterList.css';

function ChapterList({ chapters = [], bookId, showAll = false }) {
  const { getProgress } = useReading();
  const progress = getProgress(bookId);
  
  const displayChapters = showAll ? chapters : chapters.slice(0, 50);
  const hasMore = !showAll && chapters.length > 50;

  const formatDate = (dateString) => {
    const date = new Date(dateString);
    const now = new Date();
    const diff = now - date;
    const days = Math.floor(diff / (1000 * 60 * 60 * 24));
    
    if (days === 0) return 'Hôm nay';
    if (days === 1) return 'Hôm qua';
    if (days < 7) return `${days} ngày trước`;
    return date.toLocaleDateString('vi-VN');
  };

  return (
    <div className="chapter-list">
      <div className="chapter-list-header">
        <h3>Danh sách chương</h3>
        <span className="chapter-count">{chapters.length} chương</span>
      </div>

      <div className="chapter-items">
        {displayChapters.map((chapter) => {
          const isRead = progress?.chapterId === chapter.id;
          
          return (
            <Link
              key={chapter.id}
              to={`/read/${bookId}/${chapter.id}`}
              className={`chapter-item ${isRead ? 'reading' : ''}`}
            >
              <div className="chapter-info">
                <span className="chapter-number">Chương {chapter.chapterNumber}</span>
                <span className="chapter-title">{chapter.title}</span>
              </div>
              <div className="chapter-meta">
                {isRead && (
                  <span className="reading-badge">Đang đọc</span>
                )}
                <span className="chapter-date">
                  {formatDate(chapter.createdAt)}
                </span>
              </div>
            </Link>
          );
        })}
      </div>

      {hasMore && (
        <div className="chapter-list-footer">
          <Link to={`/book/${bookId}/chapters`} className="btn btn-secondary">
            Xem tất cả {chapters.length} chương
          </Link>
        </div>
      )}
    </div>
  );
}

export default ChapterList;


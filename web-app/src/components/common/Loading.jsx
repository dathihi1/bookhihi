import './Loading.css';

function Loading({ size = 'md', text = '', fullScreen = false }) {
  const spinner = (
    <div className={`loading-spinner ${size}`}>
      <div className="spinner"></div>
      {text && <p className="loading-text">{text}</p>}
    </div>
  );

  if (fullScreen) {
    return <div className="loading-fullscreen">{spinner}</div>;
  }

  return spinner;
}

export function BookCardSkeleton() {
  return (
    <div className="book-card-skeleton">
      <div className="skeleton cover-skeleton"></div>
      <div className="skeleton-content">
        <div className="skeleton title-skeleton"></div>
        <div className="skeleton author-skeleton"></div>
        <div className="skeleton-row">
          <div className="skeleton tag-skeleton"></div>
          <div className="skeleton tag-skeleton"></div>
        </div>
      </div>
    </div>
  );
}

export function ChapterListSkeleton({ count = 5 }) {
  return (
    <div className="chapter-list-skeleton">
      {[...Array(count)].map((_, i) => (
        <div key={i} className="skeleton chapter-skeleton"></div>
      ))}
    </div>
  );
}

export default Loading;


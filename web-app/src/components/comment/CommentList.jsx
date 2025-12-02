import { useState, useEffect } from 'react';
import { commentService } from '../../api/commentService';
import { useAuth } from '../../contexts/AuthContext';
import CommentForm from './CommentForm';
import './CommentList.css';

function CommentList({ bookId, chapterId = null }) {
  const { isAuthenticated, user } = useAuth();
  const [comments, setComments] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchComments = async () => {
      try {
        setLoading(true);
        const response = chapterId
          ? await commentService.getChapterComments(chapterId)
          : await commentService.getBookComments(bookId);
        setComments(response.result?.content || response.result || []);
      } catch (err) {
        console.error('Error fetching comments:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchComments();
  }, [bookId, chapterId]);

  const handleNewComment = (newComment) => {
    setComments(prev => [newComment, ...prev]);
  };

  const handleLike = async (commentId) => {
    if (!isAuthenticated) return;
    try {
      await commentService.likeComment(commentId);
      setComments(prev => prev.map(c => 
        c.id === commentId ? { ...c, likes: c.likes + 1, liked: true } : c
      ));
    } catch (err) {
      console.error('Error liking comment:', err);
    }
  };

  const formatDate = (dateString) => {
    const date = new Date(dateString);
    return date.toLocaleDateString('vi-VN', {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    });
  };

  if (loading) {
    return (
      <div className="comment-list-skeleton">
        {[...Array(3)].map((_, i) => (
          <div key={i} className="skeleton comment-skeleton"></div>
        ))}
      </div>
    );
  }

  return (
    <div className="comment-list">
      <div className="comment-header">
        <h3>Bình luận ({comments.length})</h3>
      </div>

      {isAuthenticated && (
        <CommentForm
          bookId={bookId}
          chapterId={chapterId}
          onSubmit={handleNewComment}
        />
      )}

      {comments.length === 0 ? (
        <div className="no-comments">
          <p>Chưa có bình luận nào. Hãy là người đầu tiên bình luận!</p>
        </div>
      ) : (
        <div className="comments">
          {comments.map((comment) => (
            <div key={comment.id} className="comment-item">
              <div className="comment-avatar">
                {comment.user?.username?.[0]?.toUpperCase() || 'U'}
              </div>
              <div className="comment-content">
                <div className="comment-meta">
                  <span className="comment-author">{comment.user?.username}</span>
                  <span className="comment-date">{formatDate(comment.createdAt)}</span>
                </div>
                <p className="comment-text">{comment.content}</p>
                <div className="comment-actions">
                  <button 
                    className={`like-btn ${comment.liked ? 'liked' : ''}`}
                    onClick={() => handleLike(comment.id)}
                    disabled={!isAuthenticated}
                  >
                    <svg viewBox="0 0 24 24" fill={comment.liked ? 'currentColor' : 'none'} stroke="currentColor" strokeWidth="2">
                      <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                    </svg>
                    {comment.likes || 0}
                  </button>
                  <button className="reply-btn">
                    Trả lời
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default CommentList;


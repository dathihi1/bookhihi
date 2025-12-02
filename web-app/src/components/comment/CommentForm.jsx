import { useState } from 'react';
import { commentService } from '../../api/commentService';
import './CommentForm.css';

function CommentForm({ bookId, chapterId = null, onSubmit }) {
  const [content, setContent] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    
    if (!content.trim()) {
      setError('Vui lòng nhập nội dung bình luận');
      return;
    }

    try {
      setLoading(true);
      setError('');
      
      const commentData = {
        content: content.trim(),
        bookId,
        ...(chapterId && { chapterId }),
      };

      const response = await commentService.createComment(commentData);
      const newComment = response.result || response;
      
      onSubmit?.(newComment);
      setContent('');
    } catch (err) {
      setError('Không thể gửi bình luận. Vui lòng thử lại.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <form className="comment-form" onSubmit={handleSubmit}>
      {error && <p className="form-error">{error}</p>}
      
      <textarea
        value={content}
        onChange={(e) => setContent(e.target.value)}
        placeholder="Viết bình luận của bạn..."
        rows={3}
        disabled={loading}
      />
      
      <div className="form-actions">
        <button 
          type="submit" 
          className="btn btn-primary btn-sm"
          disabled={loading || !content.trim()}
        >
          {loading ? 'Đang gửi...' : 'Gửi bình luận'}
        </button>
      </div>
    </form>
  );
}

export default CommentForm;


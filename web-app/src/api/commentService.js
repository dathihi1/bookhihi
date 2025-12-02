import api from './client';

export const commentService = {
  // Get comments for a book
  async getBookComments(bookId, page = 0, size = 20) {
    return await api.get(`/comment/comments/book/${bookId}?page=${page}&size=${size}`);
  },

  // Get comments for a chapter
  async getChapterComments(chapterId, page = 0, size = 20) {
    return await api.get(`/comment/comments/chapter/${chapterId}?page=${page}&size=${size}`);
  },

  // Create a comment
  async createComment(data) {
    return await api.post('/comment/comments', data);
  },

  // Reply to a comment
  async replyToComment(commentId, content) {
    return await api.post(`/comment/comments/${commentId}/reply`, { content });
  },

  // Update a comment
  async updateComment(commentId, content) {
    return await api.put(`/comment/comments/${commentId}`, { content });
  },

  // Delete a comment
  async deleteComment(commentId) {
    return await api.delete(`/comment/comments/${commentId}`);
  },

  // Like a comment
  async likeComment(commentId) {
    return await api.post(`/comment/comments/${commentId}/like`);
  },

  // Unlike a comment
  async unlikeComment(commentId) {
    return await api.delete(`/comment/comments/${commentId}/like`);
  }
};

export default commentService;

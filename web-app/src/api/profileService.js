import api from './client';

export const profileService = {
  // Get current user profile
  async getProfile() {
    return await api.get('/profile/users/my-profile');
  },

  // Update profile
  async updateProfile(data) {
    return await api.put('/profile/users/my-profile', data);
  },

  // Get user's bookshelf
  async getBookshelf(page = 0, size = 20) {
    return await api.get(`/profile/bookshelf?page=${page}&size=${size}`);
  },

  // Add book to bookshelf
  async addToBookshelf(bookId) {
    return await api.post(`/profile/bookshelf/${bookId}`);
  },

  // Remove from bookshelf
  async removeFromBookshelf(bookId) {
    return await api.delete(`/profile/bookshelf/${bookId}`);
  },

  // Check if book is in bookshelf
  async isInBookshelf(bookId) {
    return await api.get(`/profile/bookshelf/${bookId}/check`);
  },

  // Get reading history (stored locally for now)
  async getReadingHistory(page = 0, size = 20) {
    // Reading progress is stored locally in ReadingContext
    // This is a placeholder for when backend reading-progress-service is implemented
    const history = JSON.parse(localStorage.getItem('bookhihi-reading-progress') || '{}');
    const entries = Object.entries(history).map(([bookId, data]) => ({
      bookId,
      ...data
    }));
    return { result: { content: entries.slice(page * size, (page + 1) * size) } };
  }
};

export default profileService;

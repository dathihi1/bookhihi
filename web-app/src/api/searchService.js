import api from './client';

export const searchService = {
  /**
   * Simple text search
   * @param {string} query - Search keyword
   * @param {number} page - Page number (0-based)
   * @param {number} size - Page size
   */
  async search(query, page = 0, size = 20) {
    const response = await api.get('/search/books', {
      params: { q: query, page, size }
    });
    return response;
  },

  /**
   * Advanced search with filters
   * @param {Object} params - Search parameters
   */
  async advancedSearch(params) {
    const response = await api.post('/search/books/advanced', params);
    return response;
  },

  /**
   * Get featured books
   */
  async getFeatured() {
    const response = await api.get('/search/books/featured');
    return response;
  },

  /**
   * Get top rated books
   * @param {number} minRating - Minimum rating (default 4.0)
   * @param {number} page - Page number
   * @param {number} size - Page size
   */
  async getTopRated(minRating = 4.0, page = 0, size = 10) {
    const response = await api.get('/search/books/top-rated', {
      params: { minRating, page, size }
    });
    return response;
  },

  /**
   * Search by genres
   * @param {string[]} genres - List of genres
   * @param {number} page - Page number
   * @param {number} size - Page size
   */
  async searchByGenres(genres, page = 0, size = 20) {
    const response = await api.get('/search/books/by-genres', {
      params: { genres: genres.join(','), page, size }
    });
    return response;
  }
};

export default searchService;


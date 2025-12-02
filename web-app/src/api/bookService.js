import api from './client';

export const bookService = {
  // Get all books with optional filters
  async getBooks(params = {}) {
    const { page = 0, size = 20, sort, genre, status, search } = params;
    const queryParams = new URLSearchParams();
    queryParams.append('page', page);
    queryParams.append('size', size);
    if (sort) queryParams.append('sort', sort);
    if (genre) queryParams.append('genre', genre);
    if (status) queryParams.append('status', status);
    if (search) queryParams.append('search', search);
    
    return await api.get(`/book/books?${queryParams}`);
  },

  // Get featured books for homepage
  async getFeaturedBooks() {
    return await api.get('/book/books/featured');
  },

  // Get latest updated books
  async getLatestBooks(size = 10) {
    return await api.get(`/book/books?size=${size}&sort=updatedAt,desc`);
  },

  // Get popular books
  async getPopularBooks(size = 10) {
    return await api.get(`/book/books?size=${size}&sort=viewCount,desc`);
  },

  // Get book by ID
  async getBookById(id) {
    return await api.get(`/book/books/${id}`);
  },

  // Get books by genre
  async getBooksByGenre(genre, page = 0, size = 20) {
    return await api.get(`/book/books?genre=${genre}&page=${page}&size=${size}`);
  },

  // Get all genres
  async getGenres() {
    return await api.get('/book/books/genres');
  },

  // Search books
  async searchBooks(query, page = 0, size = 20) {
    return await api.get(`/book/books?search=${encodeURIComponent(query)}&page=${page}&size=${size}`);
  },

  // Get ranking
  async getRanking(type = 'views', period = 'week', size = 20) {
    return await api.get(`/book/books/ranking?type=${type}&period=${period}&size=${size}`);
  },

  // Increment view count
  async incrementViewCount(id) {
    return await api.post(`/book/books/${id}/view`);
  },

  // Rate a book
  async rateBook(bookId, rating) {
    return await api.post(`/book/books/${bookId}/rate`, { rating });
  },

  // Add book to bookshelf (via profile service)
  async addToBookshelf(bookId) {
    return await api.post(`/profile/bookshelf/${bookId}`);
  },

  // Remove book from bookshelf (via profile service)
  async removeFromBookshelf(bookId) {
    return await api.delete(`/profile/bookshelf/${bookId}`);
  },

  // Get user's bookshelf (via profile service)
  async getBookshelf(page = 0, size = 20) {
    return await api.get(`/profile/bookshelf?page=${page}&size=${size}`);
  }
};

export default bookService;

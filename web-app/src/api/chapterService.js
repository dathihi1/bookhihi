import api from './client';

export const chapterService = {
  // Get chapters by book ID
  async getChaptersByBook(bookId, page = 0, size = 100) {
    return await api.get(`/chapter/chapters/book/${bookId}?page=${page}&size=${size}`);
  },

  // Get chapter by ID
  async getChapterById(chapterId) {
    return await api.get(`/chapter/chapters/${chapterId}`);
  },

  // Get chapter content for reading
  async getChapterContent(chapterId) {
    return await api.get(`/chapter/chapters/${chapterId}`);
  },

  // Get chapters navigation info (prev/next)
  async getChapterNavigation(bookId, chapterNumber) {
    return await api.get(`/chapter/chapters/book/${bookId}/navigation?current=${chapterNumber}`);
  }
};

export default chapterService;

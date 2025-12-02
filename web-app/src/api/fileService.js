import api from './client';

export const fileService = {
  /**
   * Upload book cover image
   * @param {number} bookId - Book ID
   * @param {File} file - Image file
   */
  async uploadCover(bookId, file) {
    const formData = new FormData();
    formData.append('file', file);
    
    const response = await api.post(`/file/files/covers/${bookId}`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    });
    return response;
  },

  /**
   * Upload user avatar
   * @param {File} file - Image file
   */
  async uploadAvatar(file) {
    const formData = new FormData();
    formData.append('file', file);
    
    const response = await api.post('/file/files/avatars', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    });
    return response;
  },

  /**
   * Upload chapter image
   * @param {number} bookId - Book ID
   * @param {number} chapterNumber - Chapter number
   * @param {File} file - Image file
   */
  async uploadChapterImage(bookId, chapterNumber, file) {
    const formData = new FormData();
    formData.append('file', file);
    
    const response = await api.post(`/file/files/chapters/${bookId}/${chapterNumber}`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    });
    return response;
  },

  /**
   * Get MinIO public URL for an image
   * @param {string} bucket - Bucket name (book-covers, user-avatars, chapter-images)
   * @param {string} fileName - File name
   */
  getImageUrl(bucket, fileName) {
    return `http://localhost:9000/${bucket}/${fileName}`;
  }
};

export default fileService;


import { createContext, useContext, useState, useEffect } from 'react';

const ReadingContext = createContext(null);

const defaultSettings = {
  fontSize: 18,
  lineHeight: 1.8,
  fontFamily: 'serif',
  maxWidth: 720,
};

export function ReadingProvider({ children }) {
  const [settings, setSettings] = useState(() => {
    const saved = localStorage.getItem('bookhihi-reading-settings');
    return saved ? JSON.parse(saved) : defaultSettings;
  });

  const [readingProgress, setReadingProgress] = useState(() => {
    const saved = localStorage.getItem('bookhihi-reading-progress');
    return saved ? JSON.parse(saved) : {};
  });

  useEffect(() => {
    localStorage.setItem('bookhihi-reading-settings', JSON.stringify(settings));
  }, [settings]);

  useEffect(() => {
    localStorage.setItem('bookhihi-reading-progress', JSON.stringify(readingProgress));
  }, [readingProgress]);

  const updateSettings = (newSettings) => {
    setSettings(prev => ({ ...prev, ...newSettings }));
  };

  const resetSettings = () => {
    setSettings(defaultSettings);
  };

  const saveProgress = (bookId, chapterId, scrollPosition = 0) => {
    setReadingProgress(prev => ({
      ...prev,
      [bookId]: {
        chapterId,
        scrollPosition,
        lastRead: new Date().toISOString(),
      }
    }));
  };

  const getProgress = (bookId) => {
    return readingProgress[bookId] || null;
  };

  const clearProgress = (bookId) => {
    setReadingProgress(prev => {
      const newProgress = { ...prev };
      delete newProgress[bookId];
      return newProgress;
    });
  };

  return (
    <ReadingContext.Provider value={{
      settings,
      updateSettings,
      resetSettings,
      saveProgress,
      getProgress,
      clearProgress,
      readingProgress,
    }}>
      {children}
    </ReadingContext.Provider>
  );
}

export function useReading() {
  const context = useContext(ReadingContext);
  if (!context) {
    throw new Error('useReading must be used within a ReadingProvider');
  }
  return context;
}

export default ReadingContext;


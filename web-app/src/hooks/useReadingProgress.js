import { useContext } from 'react';
import ReadingContext from '../contexts/ReadingContext';

export function useReadingProgress() {
  const context = useContext(ReadingContext);
  if (!context) {
    throw new Error('useReadingProgress must be used within a ReadingProvider');
  }
  return context;
}

export default useReadingProgress;


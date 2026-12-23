import { useEffect, useState } from 'react';
import axiosClient from '../../api/axiosClient';

export function AuthenticatedImage({ src, alt, className = '' }) {
  const [resolvedSrc, setResolvedSrc] = useState(() => {
    if (!src) return '';
    return src.startsWith('/api/') ? '' : src;
  });

  useEffect(() => {
    if (!src) {
      setResolvedSrc('');
      return;
    }
    if (!src.startsWith('/api/')) {
      setResolvedSrc(src);
      return;
    }

    let active = true;
    let objectUrl = '';
    const apiRelativePath = src.replace(/^\/api/, '');

    (async () => {
      try {
        const response = await axiosClient.get(apiRelativePath, { responseType: 'blob' });
        if (!active) return;
        objectUrl = URL.createObjectURL(response.data);
        setResolvedSrc(objectUrl);
      } catch {
        if (active) setResolvedSrc('');
      }
    })();

    return () => {
      active = false;
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [src]);

  if (!resolvedSrc) {
    return null;
  }

  return <img src={resolvedSrc} alt={alt} loading="lazy" decoding="async" className={className} />;
}

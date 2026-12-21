import { useEffect, useState } from 'react';
import { X, Image as ImageIcon } from 'lucide-react';
import { getPhoto } from '../lib/db.ts';

interface PhotoPreviewProps {
  photoId: string;
}

export function PhotoPreview({ photoId }: PhotoPreviewProps) {
  const [url, setUrl] = useState<string | null>(null);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    let active = true;
    let objectUrl: string | null = null;
    getPhoto(photoId).then((blob) => {
      if (!active || !blob) return;
      objectUrl = URL.createObjectURL(blob);
      setUrl(objectUrl);
    });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [photoId]);

  if (!url) {
    return (
      <span className="inline-flex h-7 w-7 items-center justify-center rounded-md border border-zinc-800 bg-zinc-900 text-zinc-500">
        <ImageIcon className="h-3.5 w-3.5" />
      </span>
    );
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="group relative h-8 w-8 overflow-hidden rounded-md border border-zinc-700/80 transition hover:border-zinc-500"
        title="View meter photo"
      >
        <img src={url} alt="Meter reading" className="h-full w-full object-cover" />
      </button>
      {open && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4 backdrop-blur-sm"
          onClick={() => setOpen(false)}
        >
          <div className="relative max-h-[85vh] max-w-2xl overflow-hidden rounded-2xl border border-zinc-800 bg-zinc-950 p-2" onClick={(e) => e.stopPropagation()}>
            <button
              type="button"
              onClick={() => setOpen(false)}
              className="absolute right-3 top-3 rounded-full bg-zinc-900/90 p-1.5 text-zinc-300 transition hover:bg-zinc-800 hover:text-white"
              aria-label="Close preview"
            >
              <X className="h-4 w-4" />
            </button>
            <img src={url} alt="Meter reading full" className="max-h-[78vh] w-auto rounded-xl object-contain" />
          </div>
        </div>
      )}
    </>
  );
}

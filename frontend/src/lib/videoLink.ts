/** Which embedded player plays an external link (the backend accepts only YouTube and Vimeo). */
export type VideoLink = { kind: 'youtube'; id: string } | { kind: 'vimeo'; id: string } | { kind: 'other' };

export function parseVideoLink(url: string): VideoLink {
  let parsed: URL;
  try {
    parsed = new URL(url);
  } catch {
    return { kind: 'other' };
  }
  const host = parsed.hostname.replace(/^www\.|^m\./, '');
  if (host === 'youtu.be') {
    const id = parsed.pathname.slice(1).split('/')[0];
    return id ? { kind: 'youtube', id } : { kind: 'other' };
  }
  if (host === 'youtube.com' || host === 'youtube-nocookie.com') {
    const v = parsed.searchParams.get('v');
    if (v) return { kind: 'youtube', id: v };
    const match = parsed.pathname.match(/^\/(embed|shorts|live)\/([\w-]+)/);
    return match ? { kind: 'youtube', id: match[2] } : { kind: 'other' };
  }
  if (host === 'vimeo.com' || host === 'player.vimeo.com') {
    const match = parsed.pathname.match(/(\d+)/);
    return match ? { kind: 'vimeo', id: match[1] } : { kind: 'other' };
  }
  return { kind: 'other' };
}

const loaded = new Map<string, Promise<void>>();

/** Loads a player API script once. */
export function loadScript(src: string): Promise<void> {
  let promise = loaded.get(src);
  if (!promise) {
    promise = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = src;
      script.async = true;
      script.onload = () => resolve();
      script.onerror = () => reject(new Error(`Could not load ${src}`));
      document.head.appendChild(script);
    });
    loaded.set(src, promise);
  }
  return promise;
}

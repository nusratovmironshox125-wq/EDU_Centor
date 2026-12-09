import { describe, expect, it } from 'vitest';
import { parseVideoLink } from './videoLink';

describe('parseVideoLink', () => {
  it.each([
    ['https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=10', 'dQw4w9WgXcQ'],
    ['https://youtu.be/dQw4w9WgXcQ', 'dQw4w9WgXcQ'],
    ['https://youtube.com/shorts/abc_DEF-123', 'abc_DEF-123'],
    ['https://www.youtube.com/embed/xyz', 'xyz'],
  ])('finds the YouTube id in %s', (url, id) => {
    expect(parseVideoLink(url)).toEqual({ kind: 'youtube', id });
  });

  it('finds the Vimeo id', () => {
    expect(parseVideoLink('https://vimeo.com/76979871')).toEqual({ kind: 'vimeo', id: '76979871' });
    expect(parseVideoLink('https://player.vimeo.com/video/76979871')).toEqual({ kind: 'vimeo', id: '76979871' });
  });

  it('anything else is not embeddable', () => {
    expect(parseVideoLink('https://example.com/video.mp4')).toEqual({ kind: 'other' });
    expect(parseVideoLink('not a url')).toEqual({ kind: 'other' });
  });
});

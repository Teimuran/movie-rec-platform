import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { YoutubeTrailer } from './YoutubeTrailer';

describe('YoutubeTrailer', () => {
  it('embeds the YouTube player directly with the trailer id', () => {
    render(<YoutubeTrailer youtubeId="zSWdZVtXT7E" title="Интерстеллар" />);

    const frame = screen.getByTitle('Трейлер: Интерстеллар');
    expect(frame).toHaveAttribute(
      'src',
      'https://www.youtube.com/embed/zSWdZVtXT7E?rel=0',
    );
  });

  it('shows a Russian placeholder when a trailer is unavailable', () => {
    render(<YoutubeTrailer youtubeId={null} title="Интерстеллар" />);
    expect(screen.getByText('Трейлер пока недоступен')).toBeInTheDocument();
  });
});

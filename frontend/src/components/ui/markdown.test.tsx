import { describe, it, expect } from 'vitest';
import { render } from '@testing-library/react';
import { Markdown } from './markdown';

describe('Markdown preserveLineBreaks', () => {
  const text = 'line one\nline two';

  it('keeps single line breaks visible when asked to', () => {
    const { container } = render(<Markdown content={text} preserveLineBreaks />);
    const p = container.querySelector('p')!;
    expect(p.className).toContain('whitespace-pre-line');
    expect(p.textContent).toBe('line one\nline two');
  });

  it('does not change other renderings by default', () => {
    const { container } = render(<Markdown content={text} />);
    expect(container.querySelector('p')!.className).not.toContain('whitespace-pre-line');
  });

  it('still sanitises HTML', () => {
    const { container } = render(<Markdown content={'a\n<script>alert(1)</script>'} preserveLineBreaks />);
    expect(container.querySelector('script')).toBeNull();
  });
});

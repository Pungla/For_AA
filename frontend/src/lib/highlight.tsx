import type { ReactNode } from 'react';

// выделяем слово в примере, отбрасывая "to" у глаголов и артикли
export function highlight(example: string, word: string): ReactNode {
  const shortWord = word.replace(/^(to|the|a|an|der|die|das|le|la|les|el|il|lo)\s+/i, '').replace(/^l['’]/i, '');
  for (const candidate of [word, shortWord]) {
    const index = example.toLowerCase().indexOf(candidate.toLowerCase());
    if (candidate.length > 1 && index >= 0) {
      return (
        <>
          {example.slice(0, index)}
          <mark>{example.slice(index, index + candidate.length)}</mark>
          {example.slice(index + candidate.length)}
        </>
      );
    }
  }
  return example;
}

import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render } from '@testing-library/react';
import { Provider } from 'react-redux';

import { store } from '../../store';
import { AudioPlayer } from './AudioPlayer';

afterEach(() => {
  vi.restoreAllMocks();
  cleanup();
});

describe('AudioPlayer presentation behavior', () => {
  it('does not auto-play music on initial mount or first document click', () => {
    const playSpy = vi.spyOn(HTMLMediaElement.prototype, 'play').mockResolvedValue(undefined);
    vi.spyOn(globalThis, 'fetch').mockResolvedValue({ ok: false } as Response);

    render(
      <Provider store={store}>
        <AudioPlayer />
      </Provider>,
    );

    fireEvent.click(document.body);
    fireEvent.click(document);

    expect(playSpy).not.toHaveBeenCalled();
  });
});

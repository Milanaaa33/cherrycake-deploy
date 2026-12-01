import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router-dom';

import { store } from '../store';
import { resetWarmupState } from '../utils/backendWarmup';
import Menu from './Menu';

const apiGetMock = vi.hoisted(() => vi.fn());

vi.mock('../api/client', () => ({
  api: {
    get: apiGetMock,
  },
}));

function renderMenu() {
  return render(
    <Provider store={store}>
      <MemoryRouter>
        <Menu />
      </MemoryRouter>
    </Provider>,
  );
}

afterEach(() => {
  vi.clearAllMocks();
  resetWarmupState();
  cleanup();
});

describe('Menu page DB wake-up timer', () => {
  it('shows the DB startup countdown panel while loading and renders products once ready', async () => {
    let resolveProducts!: (value: { data: unknown[] }) => void;

    apiGetMock.mockImplementation((url: string) => {
      if (url === '/categories') {
        return Promise.resolve({ data: [{ id: 1, name: 'Cakes' }] });
      }
      return new Promise((resolve) => {
        resolveProducts = resolve;
      });
    });

    const { container } = renderMenu();

    expect(container.querySelector('.cc-menu-db-timer')).not.toBeNull();
    expect(screen.getByText('Waking up the Database & Menu')).toBeTruthy();

    resolveProducts({
      data: [
        {
          id: 101,
          name: 'Classic Cherry Cheesecake',
          description: 'Silky mascarpone and ruby cherry glaze.',
          price: 120000,
          photoUrl: null,
          inStock: true,
        },
      ],
    });

    await waitFor(() => {
      expect(container.querySelector('.cc-menu-db-timer')).toBeNull();
    });

    expect(screen.getByText('Classic Cherry Cheesecake')).toBeTruthy();
  });
});

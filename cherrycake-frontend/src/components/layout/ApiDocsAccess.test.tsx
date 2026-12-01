import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router-dom';

import { store } from '../../store';
import { clearAuth, saveAuth } from '../../utils/auth';
import { Header } from './Header';
import { Footer } from './Footer';

vi.mock('../../api/client', () => ({
  api: {
    get: vi.fn().mockRejectedValue(new Error('offline in test')),
  },
}));

function renderLayout() {
  return render(
    <Provider store={store}>
      <MemoryRouter>
        <Header />
        <Footer />
      </MemoryRouter>
    </Provider>,
  );
}

afterEach(() => {
  cleanup();
  clearAuth();
});

describe('API Docs visibility by role', () => {
  it('hides API Docs and Swagger links for signed-out visitors', () => {
    const { container } = renderLayout();
    expect(screen.queryByText('API Docs')).toBeNull();
    expect(container.querySelector('a[href="/swagger.html"]')).toBeNull();
    expect(container.querySelector('a[href="/v3/api-docs"]')).toBeNull();
  });

  it('hides API Docs and Swagger links for CUSTOMER and STAFF accounts', () => {
    saveAuth('tok-customer', 'guest@example.com', 'CUSTOMER');
    const first = renderLayout();
    expect(first.container.querySelector('a[href="/swagger.html"]')).toBeNull();
    cleanup();

    saveAuth('tok-staff', 'staff@example.com', 'STAFF');
    const second = renderLayout();
    expect(second.container.querySelector('a[href="/swagger.html"]')).toBeNull();
    expect(second.container.querySelector('a[href="/v3/api-docs"]')).toBeNull();
  });

  it('shows API Docs and Swagger links when signed in as ADMIN', () => {
    saveAuth('tok-admin', 'admin@example.com', 'ADMIN');
    const { container } = renderLayout();
    expect(screen.getByText('API Docs')).toBeTruthy();
    expect(container.querySelectorAll('a[href="/swagger.html"]').length).toBeGreaterThanOrEqual(2);
    expect(container.querySelector('a[href="/v3/api-docs"]')).not.toBeNull();
  });
});

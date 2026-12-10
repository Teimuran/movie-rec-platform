import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it } from 'vitest';
import { degradedModeStore } from '../../api/client';
import DegradedModeBanner from './DegradedModeBanner';

describe('DegradedModeBanner', () => {
  beforeEach(() => {
    degradedModeStore.reset();
    degradedModeStore.mark();
  });

  it('renders the exact Russian degraded mode message and can be dismissed', async () => {
    const user = userEvent.setup();
    render(<DegradedModeBanner />);

    expect(
      screen.getByText(
        'Внешний каталог временно недоступен. Поиск работает по ранее сохраненным фильмам системы',
      ),
    ).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Скрыть уведомление' }));

    expect(
      screen.queryByText(
        'Внешний каталог временно недоступен. Поиск работает по ранее сохраненным фильмам системы',
      ),
    ).not.toBeInTheDocument();
  });
});

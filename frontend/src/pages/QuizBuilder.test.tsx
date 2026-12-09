import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { QuizBuilder } from './QuizBuilder';
import { jsonResponse } from '../test/render';

describe('QuizBuilder', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('sends every question with exactly one correct option', async () => {
    const fetchMock = vi.fn(async (_input: Request) => jsonResponse(201, { data: { id: 'q1' } }));
    vi.stubGlobal('fetch', fetchMock);
    render(
      <QueryClientProvider client={new QueryClient()}>
        <QuizBuilder assignmentId="a1" />
      </QueryClientProvider>,
    );

    await userEvent.type(screen.getByLabelText('1-savol matni'), '2 + 2 = ?');
    await userEvent.type(screen.getByPlaceholderText('1-variant'), '3');
    await userEvent.type(screen.getByPlaceholderText('2-variant'), '4');
    await userEvent.click(screen.getAllByLabelText("To'g'ri javob")[1]);
    await userEvent.click(screen.getByRole('button', { name: 'Testni saqlash' }));

    await waitFor(() => expect(fetchMock).toHaveBeenCalled());
    const request = fetchMock.mock.calls[0][0];
    expect(request.url).toContain('/api/v1/assignments/a1/quiz');
    expect(await request.json()).toEqual({
      timeLimitMin: 20,
      maxAttempts: 1,
      questions: [{ text: '2 + 2 = ?', options: [{ text: '3', correct: false }, { text: '4', correct: true }] }],
    });
  });
});

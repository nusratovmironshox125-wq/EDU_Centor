import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Learning } from '../api';
import { Card, ErrorBox } from '../components/ui';

type Draft = { text: string; options: string[]; correct: number };

const emptyQuestion = (): Draft => ({ text: '', options: ['', ''], correct: 0 });

/** Teacher builds the quiz of a QUIZ assignment: single choice, exactly one correct option per question. */
export function QuizBuilder({ assignmentId }: { assignmentId: string }) {
  const queryClient = useQueryClient();
  const [timeLimitMin, setTimeLimitMin] = useState('20');
  const [maxAttempts, setMaxAttempts] = useState('1');
  const [questions, setQuestions] = useState<Draft[]>([emptyQuestion()]);
  const save = useMutation({
    mutationFn: () => unwrap(api.learning.POST('/api/v1/assignments/{assignmentId}/quiz', {
      params: { path: { assignmentId } },
      body: {
        timeLimitMin: Number(timeLimitMin),
        maxAttempts: Number(maxAttempts),
        questions: questions.map((q) => ({
          text: q.text,
          options: q.options.map((text, i) => ({ text, correct: i === q.correct })),
        })),
      },
    })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['assignment', assignmentId, 'quiz'] }),
  });

  function update(index: number, change: Partial<Draft>) {
    setQuestions((list) => list.map((q, i) => (i === index ? { ...q, ...change } : q)));
  }
  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate();
  }

  return (
    <Card title="Test tuzish">
      <form className="form" onSubmit={submit}>
        <div className="row">
          <label>
            Vaqt (daqiqa)
            <input type="number" min="1" max="300" value={timeLimitMin} onChange={(e) => setTimeLimitMin(e.target.value)} />
          </label>
          <label>
            Urinishlar soni
            <input type="number" min="1" max="10" value={maxAttempts} onChange={(e) => setMaxAttempts(e.target.value)} />
          </label>
        </div>
        {questions.map((q, qi) => (
          <fieldset key={qi} className="question">
            <legend>{qi + 1}-savol</legend>
            <input
              value={q.text}
              onChange={(e) => update(qi, { text: e.target.value })}
              placeholder="Savol matni"
              aria-label={`${qi + 1}-savol matni`}
              required
            />
            {q.options.map((option, oi) => (
              <div key={oi} className="option">
                <input
                  type="radio"
                  name={`correct-${qi}`}
                  checked={q.correct === oi}
                  onChange={() => update(qi, { correct: oi })}
                  aria-label="To'g'ri javob"
                />
                <input
                  value={option}
                  onChange={(e) => update(qi, { options: q.options.map((o, i) => (i === oi ? e.target.value : o)) })}
                  placeholder={`${oi + 1}-variant`}
                  required
                />
                {q.options.length > 2 && (
                  <button
                    type="button"
                    className="link"
                    onClick={() => update(qi, {
                      options: q.options.filter((_, i) => i !== oi),
                      correct: q.correct === oi ? 0 : q.correct > oi ? q.correct - 1 : q.correct,
                    })}
                  >
                    olib tashlash
                  </button>
                )}
              </div>
            ))}
            <div className="actions">
              {q.options.length < 6 && (
                <button type="button" onClick={() => update(qi, { options: [...q.options, ''] })}>
                  + variant
                </button>
              )}
              {questions.length > 1 && (
                <button type="button" className="link" onClick={() => setQuestions((l) => l.filter((_, i) => i !== qi))}>
                  Savolni olib tashlash
                </button>
              )}
            </div>
          </fieldset>
        ))}
        <button type="button" onClick={() => setQuestions((l) => [...l, emptyQuestion()])}>
          + savol
        </button>
        <p className="muted">Belgilangan doiracha — to'g'ri javob. Talabalar to'g'ri javoblarni hech qachon ko'rmaydi.</p>
        <ErrorBox error={save.error} />
        <button className="primary" disabled={save.isPending}>
          Testni saqlash
        </button>
      </form>
    </Card>
  );
}

export function QuizPreview({ quiz }: { quiz: Learning['schemas']['TeacherQuizResponse'] }) {
  return (
    <Card title={`Test: ${quiz.questions?.length ?? 0} ta savol · ${quiz.timeLimitMin} daqiqa · ${quiz.maxAttempts} urinish`}>
      <ol className="quiz-preview">
        {quiz.questions?.map((q) => (
          <li key={q.id}>
            {q.text}
            <ul>
              {q.options?.map((o) => (
                <li key={o.id} className={o.correct ? 'ok' : ''}>
                  {o.correct ? '✓ ' : ''}
                  {o.text}
                </li>
              ))}
            </ul>
          </li>
        ))}
      </ol>
    </Card>
  );
}

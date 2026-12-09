import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Learning } from '../api';
import { Card, ErrorBox, Loader, Stat } from '../components/ui';
import { clock, percent } from '../lib/format';

type Attempt = Learning['schemas']['AttemptResponse'];
type Result = Learning['schemas']['AttemptResultResponse'];

/** Quiz as a student sees it (no correct answers, BR-12). */
interface StudentQuiz {
  id: string;
  assignmentId: string;
  timeLimitMin: number;
  maxAttempts: number;
  attemptsUsed: number;
  questions: { id: string; text: string; options: { id: string; text: string }[] }[];
}

export function QuizPage() {
  const { id = '' } = useParams();
  const queryClient = useQueryClient();
  const quiz = useQuery({
    queryKey: ['assignment', id, 'quiz'],
    queryFn: async () => (await unwrap(api.learning.GET('/api/v1/assignments/{assignmentId}/quiz', {
      params: { path: { assignmentId: id } },
    }))) as unknown as StudentQuiz,
  });
  const [attempt, setAttempt] = useState<Attempt | null>(null);
  const [result, setResult] = useState<Result | null>(null);
  const start = useMutation({
    mutationFn: () => unwrap(api.learning.POST('/api/v1/quizzes/{quizId}/attempts', {
      params: { path: { quizId: quiz.data!.id } },
    })),
    onSuccess: setAttempt,
  });
  const finished = (r: Result) => {
    setAttempt(null);
    setResult(r);
    queryClient.invalidateQueries({ queryKey: ['assignment', id, 'quiz'] });
  };

  const q = quiz.data;
  return (
    <Loader loading={quiz.isLoading} error={quiz.error}>
      <p className="crumbs">
        <Link to={`/assignments/${id}`}>← Vazifaga qaytish</Link>
      </p>
      <h1>Test</h1>
      {q && result && <ResultCard result={result} />}
      {q && !attempt && !result && (
        <Card>
          <p>
            {q.questions.length} ta savol · {q.timeLimitMin} daqiqa · urinishlar: {q.attemptsUsed}/{q.maxAttempts}
          </p>
          <p className="muted">Javoblaringiz avtomatik saqlanadi. Vaqt tugasa test o‘zi topshiriladi.</p>
          <ErrorBox error={start.error} />
          <button className="primary" onClick={() => start.mutate()} disabled={start.isPending}>
            {q.attemptsUsed > 0 ? 'Davom ettirish / qayta boshlash' : 'Boshlash'}
          </button>
        </Card>
      )}
      {q && attempt && <AttemptView quiz={q} attempt={attempt} onFinished={finished} />}
    </Loader>
  );
}

function AttemptView({ quiz, attempt, onFinished }: {
  quiz: StudentQuiz;
  attempt: Attempt;
  onFinished: (result: Result) => void;
}) {
  const attemptId = attempt.id!;
  const [answers, setAnswers] = useState<Record<string, string>>(attempt.answers ?? {});
  const deadline = useRef(Date.now() + (attempt.secondsLeft ?? 0) * 1000);
  const [left, setLeft] = useState(attempt.secondsLeft ?? 0);
  const [saveState, setSaveState] = useState<'saved' | 'saving' | 'error'>('saved');

  const save = useCallback(async (next: Record<string, string>) => {
    setSaveState('saving');
    try {
      await unwrap(api.learning.PUT('/api/v1/attempts/{attemptId}/answers', {
        params: { path: { attemptId } },
        body: { answers: Object.entries(next).map(([questionId, optionId]) => ({ questionId, optionId })) },
      }));
      setSaveState('saved');
    } catch {
      setSaveState('error');
    }
  }, [attemptId]);

  const submit = useMutation({
    mutationFn: async () => {
      await save(answers);
      return unwrap(api.learning.POST('/api/v1/attempts/{attemptId}/submit', { params: { path: { attemptId } } }));
    },
    onSuccess: onFinished,
  });

  // The server owns the timer; the page only shows it and submits when it runs out.
  useEffect(() => {
    const timer = setInterval(() => {
      const seconds = Math.max(0, Math.round((deadline.current - Date.now()) / 1000));
      setLeft(seconds);
      if (seconds === 0) {
        clearInterval(timer);
        submit.mutate();
      }
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  function choose(questionId: string, optionId: string) {
    const next = { ...answers, [questionId]: optionId };
    setAnswers(next);
    void save(next);
  }

  const answered = Object.keys(answers).length;
  return (
    <>
      <div className="quiz-bar">
        <span className={left < 60 ? 'timer bad' : 'timer'}>⏱ {clock(left)}</span>
        <span>
          {answered}/{quiz.questions.length} javob
        </span>
        <span className="muted">
          {saveState === 'saving' ? 'Saqlanmoqda…' : saveState === 'error' ? 'Saqlanmadi, qayta urinib ko‘ring' : 'Saqlandi'}
        </span>
      </div>
      {quiz.questions.map((question, index) => (
        <Card key={question.id} title={`${index + 1}. ${question.text}`}>
          <div className="options">
            {question.options.map((option) => (
              <label key={option.id} className={`choice ${answers[question.id] === option.id ? 'selected' : ''}`}>
                <input
                  type="radio"
                  name={question.id}
                  checked={answers[question.id] === option.id}
                  onChange={() => choose(question.id, option.id)}
                />
                {option.text}
              </label>
            ))}
          </div>
        </Card>
      ))}
      <ErrorBox error={submit.error} />
      <button className="primary" onClick={() => submit.mutate()} disabled={submit.isPending}>
        Topshirish
      </button>
    </>
  );
}

function ResultCard({ result }: { result: Result }) {
  const score = result.scorePercent ?? 0;
  return (
    <Card title={result.status === 'AUTO_SUBMITTED' ? 'Vaqt tugadi — test topshirildi' : 'Test topshirildi'}>
      <div className="stats">
        <Stat label="Natija" value={percent(score)} tone={score >= 70 ? 'good' : score >= 50 ? 'warn' : 'bad'} />
        <Stat label="To‘g‘ri javoblar" value={`${result.correctCount}/${result.totalQuestions}`} />
      </div>
    </Card>
  );
}

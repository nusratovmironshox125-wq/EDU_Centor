import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Learning } from '../api';
import { download, postForm } from '../api/http';
import { useUser } from '../auth/AuthContext';
import { Card, Empty, ErrorBox, Loader, Spinner, Table } from '../components/ui';
import { dateTime, percent } from '../lib/format';
import { QuizBuilder, QuizPreview } from './QuizBuilder';

type Assignment = Learning['schemas']['AssignmentResponse'];
type Submission = Learning['schemas']['SubmissionResponse'];

const TYPE_HINT: Record<string, string> = {
  FILE: 'Fayl yuklang (PDF, DOCX, rasm yoki ZIP)',
  TEXT: 'Javobingizni matn ko‘rinishida yozing',
  LINK: 'Ishingizga havola yuboring (GitHub, Google Docs…)',
  QUIZ: 'Onlayn test',
};

export function AssignmentPage() {
  const { id = '' } = useParams();
  const user = useUser();
  const assignment = useQuery({
    queryKey: ['assignment', id],
    queryFn: () => unwrap(api.learning.GET('/api/v1/assignments/{id}', { params: { path: { id } } })),
  });
  const a = assignment.data;
  return (
    <Loader loading={assignment.isLoading} error={assignment.error}>
      {a && (
        <>
          <p className="crumbs">
            <Link to={`/groups/${a.groupId}`}>← Guruhga qaytish</Link>
          </p>
          <h1>{a.title}</h1>
          <Card>
            <p className="muted">
              {TYPE_HINT[a.type ?? '']} · Muddat: <strong>{dateTime(a.deadline)}</strong> · Maks. ball: {a.maxScore}
            </p>
            {a.description && <p className="pre">{a.description}</p>}
          </Card>
          {user.role === 'STUDENT' && a.type === 'QUIZ' && (
            <Card>
              <Link className="button primary" to={`/assignments/${a.id}/quiz`}>
                Testni boshlash
              </Link>
            </Card>
          )}
          {user.role === 'STUDENT' && a.type !== 'QUIZ' && <StudentSubmission assignment={a} />}
          {user.role !== 'STUDENT' && a.type === 'QUIZ' && <TeacherQuiz assignment={a} />}
          {user.role !== 'STUDENT' && a.type !== 'QUIZ' && <Submissions assignment={a} />}
        </>
      )}
    </Loader>
  );
}

function StudentSubmission({ assignment }: { assignment: Assignment }) {
  const queryClient = useQueryClient();
  const id = assignment.id!;
  const mine = useQuery({
    queryKey: ['assignment', id, 'mine'],
    queryFn: () => unwrap(api.learning.GET('/api/v1/assignments/{assignmentId}/submissions/mine', {
      params: { path: { assignmentId: id } },
    })),
  });
  const [text, setText] = useState('');
  const [link, setLink] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const send = useMutation({
    mutationFn: () => {
      const form = new FormData();
      if (assignment.type === 'FILE' && file) form.append('file', file);
      if (assignment.type === 'TEXT') form.append('text', text);
      if (assignment.type === 'LINK') form.append('link', link);
      return postForm<Submission>(`/api/v1/assignments/${id}/submissions`, form);
    },
    onSuccess: () => {
      setText('');
      setLink('');
      setFile(null);
      queryClient.invalidateQueries({ queryKey: ['assignment', id, 'mine'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    send.mutate();
  }
  const late = assignment.deadline ? Date.now() > Date.parse(assignment.deadline) : false;
  return (
    <>
      <Card title="Javob yuborish">
        {late && <p className="warn">Muddat o‘tgan: javob “kechikkan” deb belgilanadi.</p>}
        <form className="form" onSubmit={submit}>
          {assignment.type === 'FILE' && (
            <label>
              Fayl (20 MB gacha)
              <input type="file" onChange={(e) => setFile(e.target.files?.[0] ?? null)} required />
            </label>
          )}
          {assignment.type === 'TEXT' && (
            <label>
              Javob
              <textarea rows={8} value={text} onChange={(e) => setText(e.target.value)} required />
            </label>
          )}
          {assignment.type === 'LINK' && (
            <label>
              Havola
              <input type="url" value={link} onChange={(e) => setLink(e.target.value)} required placeholder="https://…" />
            </label>
          )}
          <ErrorBox error={send.error} />
          <button className="primary" disabled={send.isPending}>
            {send.isPending ? 'Yuborilmoqda…' : 'Yuborish'}
          </button>
          {send.isSuccess && <p className="ok">Javob qabul qilindi.</p>}
        </form>
      </Card>
      <Card title="Yuborgan javoblarim">
        <Loader loading={mine.isLoading} error={mine.error}>
          {mine.data?.length === 0 && <Empty>Hali javob yubormagansiz</Empty>}
          <ul className="list">
            {[...(mine.data ?? [])].reverse().map((s) => (
              <li key={s.id} className="list-item">
                <strong>{s.version}-versiya</strong> · {dateTime(s.submittedAt)}
                {s.late && <span className="badge yellow">kechikkan</span>}
                {s.gradePercent !== undefined && s.gradePercent !== null && (
                  <span className="badge green">Baho: {percent(s.gradePercent)}</span>
                )}
                <SubmissionContent submission={s} />
              </li>
            ))}
          </ul>
        </Loader>
      </Card>
    </>
  );
}

function SubmissionContent({ submission: s }: { submission: Submission }) {
  const [error, setError] = useState<unknown>(null);
  if (s.textContent) return <p className="pre">{s.textContent}</p>;
  if (s.link) {
    return (
      <p>
        <a href={s.link} target="_blank" rel="noreferrer noopener">
          {s.link}
        </a>
      </p>
    );
  }
  if (s.fileName) {
    return (
      <p>
        <button
          className="link"
          onClick={() => download(`/api/v1/submissions/${s.id}/file`, s.fileName!).catch(setError)}
        >
          📎 {s.fileName}
        </button>
        <ErrorBox error={error} />
      </p>
    );
  }
  return null;
}

/** Teacher: latest version of every student, with grading (score from 0 to max score). */
function Submissions({ assignment }: { assignment: Assignment }) {
  const id = assignment.id!;
  const [filter, setFilter] = useState<'all' | 'ungraded' | 'late'>('all');
  const query = filter === 'ungraded' ? { graded: false } : filter === 'late' ? { late: true } : {};
  const list = useQuery({
    queryKey: ['assignment', id, 'submissions', filter],
    queryFn: () => unwrap(api.learning.GET('/api/v1/assignments/{assignmentId}/submissions', {
      params: { path: { assignmentId: id }, query },
    })),
  });
  return (
    <Card
      title="Javoblar"
      actions={
        <select value={filter} onChange={(e) => setFilter(e.target.value as typeof filter)} aria-label="Filtr">
          <option value="all">Hammasi</option>
          <option value="ungraded">Baholanmagan</option>
          <option value="late">Kechikkan</option>
        </select>
      }
    >
      <Loader loading={list.isLoading} error={list.error}>
        {list.data?.length === 0 && <Empty>Javoblar yo‘q</Empty>}
        <Table>
          <thead>
            <tr>
              <th>O‘quvchi</th>
              <th>Javob</th>
              <th>Yuborilgan</th>
              <th>Baho</th>
            </tr>
          </thead>
          <tbody>
            {list.data?.map((s) => (
              <tr key={s.id}>
                <td>
                  {s.studentName}
                  <div className="muted">{s.version}-versiya</div>
                </td>
                <td>
                  <SubmissionContent submission={s} />
                </td>
                <td>
                  {dateTime(s.submittedAt)}
                  {s.late && <span className="badge yellow">kechikkan</span>}
                </td>
                <td>
                  <GradeCell submission={s} assignment={assignment} />
                </td>
              </tr>
            ))}
          </tbody>
        </Table>
      </Loader>
    </Card>
  );
}

function GradeCell({ submission, assignment }: { submission: Submission; assignment: Assignment }) {
  const queryClient = useQueryClient();
  const user = useUser();
  const [score, setScore] = useState('');
  const grade = useMutation({
    mutationFn: () => unwrap(api.learning.PUT('/api/v1/submissions/{id}/grade', {
      params: { path: { id: submission.id! } },
      body: { score: Number(score) },
    })),
    onSuccess: () => {
      setScore('');
      queryClient.invalidateQueries({ queryKey: ['assignment', assignment.id, 'submissions'] });
    },
  });
  const current = submission.gradePercent;
  if (user.role !== 'TEACHER') return <>{current === undefined || current === null ? '—' : percent(current)}</>;
  return (
    <form
      className="inline"
      onSubmit={(e) => {
        e.preventDefault();
        grade.mutate();
      }}
    >
      {current !== undefined && current !== null && <span className="badge green">{percent(current)}</span>}
      <input
        type="number"
        min="0"
        max={assignment.maxScore}
        step="0.5"
        value={score}
        onChange={(e) => setScore(e.target.value)}
        placeholder={`0–${assignment.maxScore}`}
        aria-label="Ball"
        required
      />
      <button disabled={grade.isPending}>{current === undefined || current === null ? 'Baholash' : 'O‘zgartirish'}</button>
      <ErrorBox error={grade.error} />
    </form>
  );
}

function TeacherQuiz({ assignment }: { assignment: Assignment }) {
  const id = assignment.id!;
  const quiz = useQuery({
    queryKey: ['assignment', id, 'quiz'],
    retry: false,
    queryFn: () => unwrap(api.learning.GET('/api/v1/assignments/{assignmentId}/quiz', {
      params: { path: { assignmentId: id } },
    })),
  });
  const notFound = (quiz.error as { status?: number } | null)?.status === 404;
  if (quiz.isLoading) return <Spinner />;
  if (notFound) return <QuizBuilder assignmentId={id} />;
  if (quiz.error) return <ErrorBox error={quiz.error} />;
  return <QuizPreview quiz={quiz.data as Learning['schemas']['TeacherQuizResponse']} />;
}

import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap } from '../../api';
import { useUser } from '../../auth/AuthContext';
import { Card, ErrorBox, Loader, Table } from '../../components/ui';
import { percent } from '../../lib/format';

const COMPONENT: Record<string, string> = { ASSIGNMENT: 'Vazifa', EXAM: 'Imtihon', QUIZ: 'Test' };

/** Final grades in the course's scheme (BR-08, BR-09) and the exam grade form. */
export function GradebookTab({ groupId }: { groupId: string }) {
  const user = useUser();
  const book = useQuery({
    queryKey: ['group', groupId, 'gradebook'],
    queryFn: () => unwrap(api.learning.GET('/api/v1/groups/{groupId}/gradebook', { params: { path: { groupId } } })),
  });
  const components = Object.keys(book.data?.weights ?? {});
  return (
    <>
      <Card
        title="Baholar jurnali"
        actions={
          <span className="muted">
            {components.map((c) => `${COMPONENT[c] ?? c} ${book.data?.weights?.[c]}%`).join(' · ')}
          </span>
        }
      >
        <Loader loading={book.isLoading} error={book.error}>
          <Table>
            <thead>
              <tr>
                <th>O'quvchi</th>
                {components.map((c) => (
                  <th key={c}>{COMPONENT[c] ?? c}</th>
                ))}
                <th>Yakuniy %</th>
                <th>Baho</th>
              </tr>
            </thead>
            <tbody>
              {book.data?.students?.map((row) => (
                <tr key={row.studentId}>
                  <td>{row.fullName}</td>
                  {components.map((c) => (
                    <td key={c}>{percent(row.finalGrade?.componentAverages?.[c])}</td>
                  ))}
                  <td>{percent(row.finalGrade?.percent)}</td>
                  <td>
                    <strong>{row.finalGrade?.grade ?? '—'}</strong>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Loader>
      </Card>
      {user.role === 'TEACHER' && book.data && (
        <ExamGradeForm groupId={groupId} students={book.data.students?.map((s) => ({ id: s.studentId!, name: s.fullName ?? '' })) ?? []} />
      )}
    </>
  );
}

function ExamGradeForm({ groupId, students }: { groupId: string; students: { id: string; name: string }[] }) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState({ studentId: '', title: 'Imtihon', valuePercent: '' });
  const save = useMutation({
    mutationFn: () => unwrap(api.learning.POST('/api/v1/groups/{groupId}/grades', {
      params: { path: { groupId } },
      body: {
        studentId: form.studentId,
        component: 'EXAM',
        title: form.title,
        valuePercent: Number(form.valuePercent),
      },
    })),
    onSuccess: () => {
      setForm({ ...form, valuePercent: '' });
      queryClient.invalidateQueries({ queryKey: ['group', groupId, 'gradebook'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate();
  }
  return (
    <Card title="Imtihon bahosi">
      <form className="row" onSubmit={submit}>
        <select value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })} required>
          <option value="">O'quvchini tanlang</option>
          {students.map((s) => (
            <option key={s.id} value={s.id}>
              {s.name}
            </option>
          ))}
        </select>
        <input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
        <input
          type="number"
          min="0"
          max="100"
          placeholder="%"
          value={form.valuePercent}
          onChange={(e) => setForm({ ...form, valuePercent: e.target.value })}
          required
        />
        <button className="primary" disabled={save.isPending}>
          Saqlash
        </button>
      </form>
      <ErrorBox error={save.error} />
    </Card>
  );
}

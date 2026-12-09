import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { Card, Empty, ErrorBox, Loader, Table } from '../components/ui';
import { money } from '../lib/format';

const COMPONENT: Record<string, string> = { ASSIGNMENT: 'Uy vazifasi', EXAM: 'Imtihon', QUIZ: 'Test' };

export function CoursesPage() {
  const courses = useQuery({
    queryKey: ['courses'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/courses', { params: { query: { size: 100, sort: ['name'] } } })),
  });
  return (
    <>
      <h1>Yo'nalishlar va kurslar</h1>
      <Card title="Kurslar">
        <Loader loading={courses.isLoading} error={courses.error}>
          {courses.data?.content?.length === 0 && <Empty>Hali kurs yo'q</Empty>}
          <Table>
            <thead>
              <tr>
                <th>Kurs</th>
                <th>Yo'nalish</th>
                <th>Baholash</th>
                <th>Og'irliklar</th>
                <th>Oylik narx</th>
              </tr>
            </thead>
            <tbody>
              {courses.data?.content?.map((c) => (
                <tr key={c.id}>
                  <td>{c.name}</td>
                  <td>{c.subjectName}</td>
                  <td>{c.gradingSchemeCode}</td>
                  <td>
                    {Object.entries(c.weights ?? {})
                      .map(([k, v]) => `${COMPONENT[k] ?? k} ${v}%`)
                      .join(', ')}
                  </td>
                  <td>{money(c.monthlyPrice)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Loader>
      </Card>
      <div className="grid-2">
        <SubjectForm />
        <CourseForm />
      </div>
    </>
  );
}

function SubjectForm() {
  const queryClient = useQueryClient();
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const subjects = useQuery({
    queryKey: ['subjects'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/subjects', { params: { query: { size: 100 } } })),
  });
  const create = useMutation({
    mutationFn: () => unwrap(api.academic.POST('/api/v1/subjects', {
      body: { name, description: description || undefined },
    })),
    onSuccess: () => {
      setName('');
      setDescription('');
      queryClient.invalidateQueries({ queryKey: ['subjects'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }
  return (
    <Card title="Yo'nalishlar">
      <ul className="list compact">
        {subjects.data?.content?.map((s) => (
          <li key={s.id}>
            <strong>{s.name}</strong> {s.description && <span className="muted">— {s.description}</span>}
          </li>
        ))}
      </ul>
      <form className="form" onSubmit={submit}>
        <label>
          Yangi yo'nalish
          <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Masalan: Ingliz tili" required />
        </label>
        <label>
          Tavsif
          <input value={description} onChange={(e) => setDescription(e.target.value)} />
        </label>
        <ErrorBox error={create.error} />
        <button className="primary" disabled={create.isPending}>
          Qo'shish
        </button>
      </form>
    </Card>
  );
}

function CourseForm() {
  const queryClient = useQueryClient();
  const empty = { subjectId: '', name: '', gradingSchemeId: '', monthlyPrice: '', ASSIGNMENT: '40', EXAM: '40', QUIZ: '20' };
  const [form, setForm] = useState(empty);
  const subjects = useQuery({
    queryKey: ['subjects'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/subjects', { params: { query: { size: 100 } } })),
  });
  const schemes = useQuery({
    queryKey: ['grading-schemes'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/grading-schemes', { params: { query: { size: 20 } } })),
  });
  const weightSum = Number(form.ASSIGNMENT) + Number(form.EXAM) + Number(form.QUIZ);
  const create = useMutation({
    mutationFn: () => unwrap(api.academic.POST('/api/v1/courses', {
      body: {
        subjectId: form.subjectId,
        name: form.name,
        gradingSchemeId: form.gradingSchemeId,
        monthlyPrice: Number(form.monthlyPrice),
        weights: { ASSIGNMENT: Number(form.ASSIGNMENT), EXAM: Number(form.EXAM), QUIZ: Number(form.QUIZ) },
      },
    })),
    onSuccess: () => {
      setForm(empty);
      queryClient.invalidateQueries({ queryKey: ['courses'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }
  return (
    <Card title="Yangi kurs">
      <form className="form" onSubmit={submit}>
        <label>
          Yo'nalish
          <select value={form.subjectId} onChange={(e) => setForm({ ...form, subjectId: e.target.value })} required>
            <option value="">Tanlang</option>
            {subjects.data?.content?.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Kurs nomi
          <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        </label>
        <div className="row">
          <label>
            Baholash tizimi
            <select
              value={form.gradingSchemeId}
              onChange={(e) => setForm({ ...form, gradingSchemeId: e.target.value })}
              required
            >
              <option value="">Tanlang</option>
              {schemes.data?.content?.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
          </label>
          <label>
            Oylik narx (so'm)
            <input
              type="number"
              min="0"
              step="1000"
              value={form.monthlyPrice}
              onChange={(e) => setForm({ ...form, monthlyPrice: e.target.value })}
              required
            />
          </label>
        </div>
        <fieldset>
          <legend>Yakuniy bahodagi ulush (%), jami 100</legend>
          <div className="row">
            {(['ASSIGNMENT', 'EXAM', 'QUIZ'] as const).map((k) => (
              <label key={k}>
                {COMPONENT[k]}
                <input type="number" min="0" max="100" value={form[k]} onChange={(e) => setForm({ ...form, [k]: e.target.value })} />
              </label>
            ))}
          </div>
          {weightSum !== 100 && <p className="warn">Hozir jami {weightSum}%</p>}
        </fieldset>
        <ErrorBox error={create.error} />
        <button className="primary" disabled={create.isPending || weightSum !== 100}>
          Kurs yaratish
        </button>
      </form>
    </Card>
  );
}

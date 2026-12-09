import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap } from '../../api';
import { useUser } from '../../auth/AuthContext';
import { Card, Empty, ErrorBox, Loader, Table } from '../../components/ui';
import { dateTime } from '../../lib/format';

const TYPE: Record<string, string> = { FILE: 'Fayl', TEXT: 'Matn', LINK: 'Havola', QUIZ: 'Test' };
const COMPONENT: Record<string, string> = { ASSIGNMENT: 'Uy vazifasi', EXAM: 'Imtihon', QUIZ: 'Test' };

export function AssignmentsTab({ groupId }: { groupId: string }) {
  const user = useUser();
  const list = useQuery({
    queryKey: ['group', groupId, 'assignments'],
    queryFn: () => unwrap(api.learning.GET('/api/v1/groups/{groupId}/assignments', {
      params: { path: { groupId }, query: { size: 100, sort: ['deadline,desc'] } },
    })),
  });
  const now = Date.now();
  return (
    <>
      <Card title="Vazifalar">
        <Loader loading={list.isLoading} error={list.error}>
          {list.data?.content?.length === 0 && <Empty>Hali vazifa yo'q</Empty>}
          <Table>
            <thead>
              <tr>
                <th>Vazifa</th>
                <th>Turi</th>
                <th>Muddat</th>
                <th>Maks. ball</th>
              </tr>
            </thead>
            <tbody>
              {list.data?.content?.map((a) => (
                <tr key={a.id}>
                  <td>
                    <Link to={`/assignments/${a.id}`}>{a.title}</Link>
                  </td>
                  <td>
                    {TYPE[a.type ?? '']} · <span className="muted">{COMPONENT[a.component ?? '']}</span>
                  </td>
                  <td className={a.deadline && Date.parse(a.deadline) < now ? 'muted' : ''}>{dateTime(a.deadline)}</td>
                  <td>{a.maxScore}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Loader>
      </Card>
      {user.role === 'TEACHER' && <CreateAssignment groupId={groupId} />}
    </>
  );
}

function CreateAssignment({ groupId }: { groupId: string }) {
  const queryClient = useQueryClient();
  const empty = { title: '', description: '', type: 'TEXT', deadline: '', maxScore: '10', component: 'ASSIGNMENT' };
  const [form, setForm] = useState(empty);
  const create = useMutation({
    mutationFn: () => unwrap(api.learning.POST('/api/v1/groups/{groupId}/assignments', {
      params: { path: { groupId } },
      body: {
        title: form.title,
        description: form.description || undefined,
        type: form.type as 'FILE' | 'TEXT' | 'LINK' | 'QUIZ',
        deadline: new Date(form.deadline).toISOString(),
        maxScore: Number(form.maxScore),
        component: (form.type === 'QUIZ' ? 'QUIZ' : form.component) as 'ASSIGNMENT' | 'EXAM' | 'QUIZ',
      },
    })),
    onSuccess: () => {
      setForm(empty);
      queryClient.invalidateQueries({ queryKey: ['group', groupId, 'assignments'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }
  return (
    <Card title="Yangi vazifa">
      <form className="form" onSubmit={submit}>
        <label>
          Nomi
          <input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
        </label>
        <label>
          Tavsif
          <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </label>
        <div className="row">
          <label>
            Turi
            <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
              {Object.entries(TYPE).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          {form.type !== 'QUIZ' && (
            <label>
              Komponent
              <select value={form.component} onChange={(e) => setForm({ ...form, component: e.target.value })}>
                <option value="ASSIGNMENT">Uy vazifasi</option>
                <option value="EXAM">Imtihon</option>
              </select>
            </label>
          )}
          <label>
            Muddat
            <input
              type="datetime-local"
              value={form.deadline}
              onChange={(e) => setForm({ ...form, deadline: e.target.value })}
              required
            />
          </label>
          <label>
            Maks. ball
            <input
              type="number"
              min="1"
              max="1000"
              value={form.maxScore}
              onChange={(e) => setForm({ ...form, maxScore: e.target.value })}
            />
          </label>
        </div>
        <ErrorBox error={create.error} />
        <button className="primary" disabled={create.isPending}>
          Yaratish
        </button>
        {form.type === 'QUIZ' && <p className="muted">Test savollarini vazifa sahifasida qo'shasiz.</p>}
      </form>
    </Card>
  );
}

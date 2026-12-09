import { useEffect, useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap } from '../../api';
import { Card, Empty, ErrorBox, Loader, Table } from '../../components/ui';
import { ATTENDANCE, date, today } from '../../lib/format';

type Status = 'PRESENT' | 'LATE' | 'ABSENT';
const STATUSES: Status[] = ['PRESENT', 'LATE', 'ABSENT'];

export function AttendanceTab({ groupId }: { groupId: string }) {
  const queryClient = useQueryClient();
  const lessons = useQuery({
    queryKey: ['group', groupId, 'lessons'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/groups/{groupId}/lessons', {
      params: { path: { groupId }, query: { size: 100, sort: ['lessonDate,desc'] } },
    })),
  });
  const [lessonId, setLessonId] = useState<string | null>(null);
  const selected = lessonId ?? lessons.data?.content?.[0]?.id ?? null;
  const [form, setForm] = useState({ lessonDate: today(), topic: '' });
  const create = useMutation({
    mutationFn: () => unwrap(api.academic.POST('/api/v1/groups/{groupId}/lessons', {
      params: { path: { groupId } },
      body: form,
    })),
    onSuccess: (lesson) => {
      setForm({ lessonDate: today(), topic: '' });
      setLessonId(lesson.id ?? null);
      queryClient.invalidateQueries({ queryKey: ['group', groupId, 'lessons'] });
    },
  });

  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }

  return (
    <div className="split">
      <Card title="Darslar">
        <form className="row" onSubmit={submit}>
          <input type="date" value={form.lessonDate} onChange={(e) => setForm({ ...form, lessonDate: e.target.value })} />
          <input
            placeholder="Mavzu"
            value={form.topic}
            onChange={(e) => setForm({ ...form, topic: e.target.value })}
            required
          />
          <button className="primary" disabled={create.isPending}>
            Dars qo'shish
          </button>
        </form>
        <ErrorBox error={create.error} />
        <Loader loading={lessons.isLoading} error={lessons.error}>
          {lessons.data?.content?.length === 0 && <Empty>Hali dars yo'q</Empty>}
          <ul className="list">
            {lessons.data?.content?.map((lesson) => (
              <li key={lesson.id}>
                <button className={`list-item ${lesson.id === selected ? 'active' : ''}`} onClick={() => setLessonId(lesson.id!)}>
                  <strong>{date(lesson.lessonDate)}</strong> <span className="muted">{lesson.topic}</span>
                </button>
              </li>
            ))}
          </ul>
        </Loader>
      </Card>
      {selected && <AttendanceSheet lessonId={selected} groupId={groupId} />}
    </div>
  );
}

/** The whole group in one request (FR-10); unmarked students start as present. */
function AttendanceSheet({ lessonId, groupId }: { lessonId: string; groupId: string }) {
  const queryClient = useQueryClient();
  const sheet = useQuery({
    queryKey: ['lesson', lessonId, 'attendance'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/lessons/{lessonId}/attendance', { params: { path: { lessonId } } })),
  });
  const students = useQuery({
    queryKey: ['group', groupId, 'students'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/groups/{groupId}/students', { params: { path: { groupId } } })),
  });
  const [marks, setMarks] = useState<Record<string, Status>>({});
  useEffect(() => {
    const next: Record<string, Status> = {};
    students.data?.filter((s) => s.status === 'ACTIVE').forEach((s) => {
      next[s.studentId!] = 'PRESENT';
    });
    sheet.data?.forEach((row) => {
      if (row.studentId && row.status) next[row.studentId] = row.status;
    });
    setMarks(next);
  }, [sheet.data, students.data]);

  const save = useMutation({
    mutationFn: () => unwrap(api.academic.PUT('/api/v1/lessons/{lessonId}/attendance', {
      params: { path: { lessonId } },
      body: { entries: Object.entries(marks).map(([studentId, status]) => ({ studentId, status })) },
    })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['lesson', lessonId] }),
  });
  const names = new Map(students.data?.map((s) => [s.studentId, s.fullName]));

  return (
    <Card title="Davomat" actions={<button className="primary" onClick={() => save.mutate()} disabled={save.isPending}>Saqlash</button>}>
      <Loader loading={sheet.isLoading || students.isLoading} error={sheet.error ?? students.error}>
        <Table>
          <thead>
            <tr>
              <th>O'quvchi</th>
              {STATUSES.map((s) => (
                <th key={s}>{ATTENDANCE[s]}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {Object.keys(marks).map((studentId) => (
              <tr key={studentId}>
                <td>{names.get(studentId) ?? studentId}</td>
                {STATUSES.map((status) => (
                  <td key={status}>
                    <input
                      type="radio"
                      aria-label={`${names.get(studentId)}: ${ATTENDANCE[status]}`}
                      name={`att-${studentId}`}
                      checked={marks[studentId] === status}
                      onChange={() => setMarks({ ...marks, [studentId]: status })}
                    />
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </Table>
        <ErrorBox error={save.error} />
        {save.isSuccess && <p className="ok">Davomat saqlandi</p>}
      </Loader>
    </Card>
  );
}

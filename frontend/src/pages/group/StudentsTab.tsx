import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Academic } from '../../api';
import { useUser } from '../../auth/AuthContext';
import { Card, Empty, ErrorBox, Loader, PaymentBadge, Table } from '../../components/ui';
import { date } from '../../lib/format';

type Group = Academic['schemas']['GroupResponse'];

const STATUS: Record<string, string> = { ACTIVE: 'Faol', FROZEN: 'Muzlatilgan', LEFT: 'Chiqqan' };

export function StudentsTab({ group }: { group: Group }) {
  const user = useUser();
  const groupId = group.id!;
  const students = useQuery({
    queryKey: ['group', groupId, 'students'],
    queryFn: () => unwrap(api.academic.GET('/api/v1/groups/{groupId}/students', {
      params: { path: { groupId } },
    })),
  });
  return (
    <>
      <Card title={`O'quvchilar (${group.enrolledCount}/${group.capacity})`}>
        <Loader loading={students.isLoading} error={students.error}>
          {students.data?.length === 0 && <Empty>Guruhda hali o'quvchi yo'q</Empty>}
          <Table>
            <thead>
              <tr>
                <th>O'quvchi</th>
                <th>Holat</th>
                <th>Qo'shilgan</th>
                <th>To'lov</th>
              </tr>
            </thead>
            <tbody>
              {students.data?.map((s) => (
                <tr key={s.enrollmentId}>
                  <td>{s.fullName}</td>
                  <td>{STATUS[s.status ?? ''] ?? s.status}</td>
                  <td>{date(s.joinedAt)}</td>
                  <td>
                    <PaymentBadge status={s.paymentStatus} />
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Loader>
      </Card>
      {user.role === 'ADMIN' && <EnrollForm groupId={groupId} />}
    </>
  );
}

/** Admin adds a student by phone; a full group answers 409 (BR-01). */
function EnrollForm({ groupId }: { groupId: string }) {
  const queryClient = useQueryClient();
  const [phone, setPhone] = useState('');
  const enroll = useMutation({
    mutationFn: async () => {
      const found = await unwrap(api.auth.GET('/api/v1/users', {
        params: { query: { q: phone.replace('+', ''), role: 'STUDENT', size: 2 } },
      }));
      const student = found.content?.[0];
      if (!student?.id) throw new Error("Bu raqamli o'quvchi topilmadi");
      return unwrap(api.academic.POST('/api/v1/groups/{groupId}/enrollments', {
        params: { path: { groupId } },
        body: { studentId: student.id },
      }));
    },
    onSuccess: () => {
      setPhone('');
      queryClient.invalidateQueries({ queryKey: ['group', groupId] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    enroll.mutate();
  }
  return (
    <Card title="O'quvchi qo'shish">
      <form className="row" onSubmit={submit}>
        <input placeholder="+998902000001" value={phone} onChange={(e) => setPhone(e.target.value)} required />
        <button className="primary" disabled={enroll.isPending}>
          Qo'shish
        </button>
      </form>
      {enroll.error instanceof Error && !(enroll.error as { status?: number }).status ? (
        <p className="error">{enroll.error.message}</p>
      ) : (
        <ErrorBox error={enroll.error} />
      )}
      {enroll.isSuccess && <p className="ok">O'quvchi guruhga qo'shildi</p>}
    </Card>
  );
}

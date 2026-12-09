import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { useStudentPicker } from '../components/Pickers';
import { Card, Empty, Loader, Table } from '../components/ui';
import { dateTime, percent } from '../lib/format';

const COMPONENT: Record<string, string> = { ASSIGNMENT: 'Uy vazifasi', EXAM: 'Imtihon', QUIZ: 'Test' };

/** Student (own) or parent (child): every grade per group with the final grade in the course's scheme. */
export function GradesPage() {
  const { studentId, picker } = useStudentPicker();
  const grades = useQuery({
    queryKey: ['grades', studentId],
    enabled: !!studentId,
    queryFn: () => unwrap(api.learning.GET('/api/v1/students/{studentId}/grades', {
      params: { path: { studentId: studentId! } },
    })),
  });
  return (
    <>
      <h1>Baholar</h1>
      {picker}
      <Loader loading={grades.isLoading && !!studentId} error={grades.error}>
        {grades.data?.groups?.length === 0 && <Empty>Hali baho yo'q</Empty>}
        {grades.data?.groups?.map((g) => (
          <Card
            key={g.groupId}
            title={`${g.groupName} · ${g.courseName ?? ''}`}
            actions={
              g.finalGrade?.grade && (
                <span className="badge blue">
                  Yakuniy: {g.finalGrade.grade} ({percent(g.finalGrade.percent)})
                </span>
              )
            }
          >
            {g.finalGrade?.componentAverages && (
              <p className="muted">
                {Object.entries(g.finalGrade.componentAverages)
                  .map(([k, v]) => `${COMPONENT[k] ?? k}: ${percent(v)}`)
                  .join(' · ')}
              </p>
            )}
            {g.grades?.length === 0 && <Empty>Bu guruhda hali baho yo'q</Empty>}
            <Table>
              <thead>
                <tr>
                  <th>Nomi</th>
                  <th>Turi</th>
                  <th>Natija</th>
                  <th>Sana</th>
                </tr>
              </thead>
              <tbody>
                {g.grades?.map((grade) => (
                  <tr key={grade.id}>
                    <td>{grade.title}</td>
                    <td>{COMPONENT[grade.component ?? ''] ?? grade.component}</td>
                    <td>{percent(grade.valuePercent)}</td>
                    <td>{dateTime(grade.updatedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </Card>
        ))}
      </Loader>
    </>
  );
}

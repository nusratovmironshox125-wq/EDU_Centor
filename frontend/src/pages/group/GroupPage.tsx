import { useState } from 'react';
import { useParams } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../../api';
import { useUser } from '../../auth/AuthContext';
import { Loader, Tabs } from '../../components/ui';
import { StudentsTab } from './StudentsTab';
import { AttendanceTab } from './AttendanceTab';
import { AssignmentsTab } from './AssignmentsTab';
import { GradebookTab } from './GradebookTab';
import { VideosTab } from './VideosTab';

type TabId = 'students' | 'attendance' | 'assignments' | 'gradebook' | 'videos';

export function GroupPage() {
  const { groupId = '' } = useParams();
  const user = useUser();
  const staff = user.role === 'ADMIN' || user.role === 'TEACHER';
  const tabs: { id: TabId; label: string }[] = staff
    ? [
        { id: 'students', label: "O'quvchilar" },
        { id: 'attendance', label: 'Davomat' },
        { id: 'assignments', label: 'Vazifalar' },
        { id: 'gradebook', label: 'Baholar' },
        { id: 'videos', label: 'Videolar' },
      ]
    : [
        { id: 'assignments', label: 'Vazifalar' },
        { id: 'videos', label: 'Videolar' },
      ];
  const [tab, setTab] = useState<TabId>(tabs[0].id);
  const group = useQuery({
    queryKey: ['group', groupId],
    enabled: staff,
    queryFn: () => unwrap(api.academic.GET('/api/v1/groups/{id}', { params: { path: { id: groupId } } })),
  });

  // Students may not read the group itself; their dashboard already lists name and course.
  const mine = useQuery({
    queryKey: ['dashboard', 'student'],
    enabled: !staff,
    queryFn: () => unwrap(api.insight.GET('/api/v1/dashboard/student')),
  });
  const own = mine.data?.groups?.find((g) => g.groupId === groupId);
  const name = group.data?.name ?? own?.groupName ?? 'Guruh';
  const course = group.data?.courseName ?? own?.courseName;
  return (
    <Loader loading={staff && group.isLoading} error={group.error}>
      <h1>
        {name} {course && <small className="muted">{course}</small>}
      </h1>
      <Tabs tabs={tabs} value={tab} onChange={setTab} />
      {tab === 'students' && group.data && <StudentsTab group={group.data} />}
      {tab === 'attendance' && <AttendanceTab groupId={groupId} />}
      {tab === 'assignments' && <AssignmentsTab groupId={groupId} />}
      {tab === 'gradebook' && <GradebookTab groupId={groupId} />}
      {tab === 'videos' && <VideosTab groupId={groupId} />}
    </Loader>
  );
}

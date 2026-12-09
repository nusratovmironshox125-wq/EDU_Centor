import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { useUser } from '../auth/AuthContext';

/** A parent's linked children (empty list for other roles). */
export function useChildren() {
  const user = useUser();
  return useQuery({
    queryKey: ['children', user.id],
    enabled: user.role === 'PARENT',
    queryFn: () => unwrap(api.auth.GET('/api/v1/users/{parentId}/children', {
      params: { path: { parentId: user.id } },
    })),
  });
}

/** The student whose data is shown: the user (student) or the chosen/first child (parent). */
export function useStudentId(selected: string | null): string | null {
  const user = useUser();
  const children = useChildren();
  if (user.role === 'STUDENT') return user.id;
  return selected ?? children.data?.[0]?.id ?? null;
}

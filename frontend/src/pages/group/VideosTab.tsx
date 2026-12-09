import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Media } from '../../api';
import { postForm } from '../../api/http';
import { useUser } from '../../auth/AuthContext';
import { Card, Empty, ErrorBox, Loader } from '../../components/ui';
import { clock, date } from '../../lib/format';

type Video = Media['schemas']['VideoResponse'];

export function VideosTab({ groupId }: { groupId: string }) {
  const user = useUser();
  const videos = useQuery({
    queryKey: ['group', groupId, 'videos'],
    queryFn: () => unwrap(api.media.GET('/api/v1/groups/{groupId}/videos', { params: { path: { groupId } } })),
  });
  return (
    <>
      <Card title="Video darslar">
        <Loader loading={videos.isLoading} error={videos.error}>
          {videos.data?.length === 0 && <Empty>Hali video yo'q</Empty>}
          <ul className="list">
            {videos.data?.map((v) => (
              <li key={v.id}>
                <Link className="list-item" to={`/videos/${v.id}`} state={{ title: v.title }}>
                  ▶ <strong>{v.title}</strong>{' '}
                  <span className="muted">
                    {v.source === 'EXTERNAL_URL' ? 'YouTube/Vimeo' : 'Fayl'}
                    {v.durationSec ? ` · ${clock(v.durationSec)}` : ''} · {date(v.createdAt)}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        </Loader>
      </Card>
      {(user.role === 'TEACHER' || user.role === 'ADMIN') && <AddVideo groupId={groupId} />}
    </>
  );
}

/** Upload a file (up to 500 MB) or add a YouTube/Vimeo link. */
function AddVideo({ groupId }: { groupId: string }) {
  const queryClient = useQueryClient();
  const [title, setTitle] = useState('');
  const [url, setUrl] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const add = useMutation({
    mutationFn: async (): Promise<Video> => {
      if (file) {
        const form = new FormData();
        form.append('file', file);
        form.append('title', title);
        return postForm<Video>(`/api/v1/groups/${groupId}/videos`, form);
      }
      return unwrap(api.media.POST('/api/v1/groups/{groupId}/videos', {
        params: { path: { groupId } },
        body: { title, url },
      } as never));
    },
    onSuccess: () => {
      setTitle('');
      setUrl('');
      setFile(null);
      queryClient.invalidateQueries({ queryKey: ['group', groupId, 'videos'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    add.mutate();
  }
  return (
    <Card title="Video qo'shish">
      <form className="form" onSubmit={submit}>
        <label>
          Sarlavha
          <input value={title} onChange={(e) => setTitle(e.target.value)} required />
        </label>
        <label>
          Fayl (MP4/WebM, 500 MB gacha)
          <input type="file" accept="video/*" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
        </label>
        {!file && (
          <label>
            yoki YouTube/Vimeo havolasi
            <input type="url" value={url} onChange={(e) => setUrl(e.target.value)} placeholder="https://youtu.be/…" />
          </label>
        )}
        <ErrorBox error={add.error} />
        <button className="primary" disabled={add.isPending || (!file && !url)}>
          {add.isPending ? 'Yuklanmoqda…' : "Qo'shish"}
        </button>
      </form>
    </Card>
  );
}

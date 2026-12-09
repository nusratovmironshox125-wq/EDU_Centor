import { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap, type Media } from '../api';
import { useUser } from '../auth/AuthContext';
import { BarChart } from '../components/BarChart';
import { Card, Empty, Loader, Stat, Table } from '../components/ui';
import { clock, dateTime, percent } from '../lib/format';
import { loadScript, parseVideoLink } from '../lib/videoLink';

type Stream = Media['schemas']['StreamUrlResponse'];

/** What the page needs from any player: where the viewer is now. */
interface Position {
  positionSec: number;
  durationSec?: number;
}
type PositionSource = () => Promise<Position | null>;

const REPORT_EVERY_MS = 10_000;

export function VideoPage() {
  const { id = '' } = useParams();
  const user = useUser();
  const navigate = useNavigate();
  const title = (useLocation().state as { title?: string } | null)?.title;
  const staff = user.role === 'TEACHER' || user.role === 'ADMIN';
  const stream = useQuery({
    queryKey: ['video', id, 'stream'],
    staleTime: Infinity,
    queryFn: () => unwrap(api.media.GET('/api/v1/videos/{id}/stream-url', { params: { path: { id } } })),
  });
  return (
    <>
      <p className="crumbs">
        <button className="link" onClick={() => navigate(-1)}>
          ← Orqaga
        </button>
      </p>
      <h1>{title ?? 'Video dars'}</h1>
      <Loader loading={stream.isLoading} error={stream.error}>
        {stream.data && <Player stream={stream.data} report={user.role === 'STUDENT'} />}
      </Loader>
      {staff && <Analytics videoId={id} />}
    </>
  );
}

/** Plays the video and, for students, sends the position every 10 s and when leaving (BR-13 resume). */
function Player({ stream, report }: { stream: Stream; report: boolean }) {
  const source = useRef<PositionSource | null>(null);
  const videoId = stream.videoId!;
  const resume = stream.resumePositionSec ?? 0;

  useEffect(() => {
    if (!report) return undefined;
    const send = async () => {
      const position = await source.current?.().catch(() => null);
      if (!position || position.positionSec <= 0) return;
      await api.media.PUT('/api/v1/videos/{id}/progress', {
        params: { path: { id: videoId } },
        body: { positionSec: Math.floor(position.positionSec), durationSec: position.durationSec ? Math.round(position.durationSec) : undefined },
      }).catch(() => undefined);
    };
    const timer = setInterval(send, REPORT_EVERY_MS);
    window.addEventListener('pagehide', send);
    return () => {
      clearInterval(timer);
      window.removeEventListener('pagehide', send);
      void send();
    };
  }, [report, videoId]);

  return (
    <Card>
      {resume > 0 && <p className="muted">{clock(resume)} dan davom ettirilmoqda</p>}
      {stream.source === 'UPLOAD' ? (
        <Html5Player url={stream.url!} resume={resume} source={source} />
      ) : (
        <ExternalPlayer url={stream.url!} resume={resume} source={source} />
      )}
    </Card>
  );
}

function Html5Player({ url, resume, source }: {
  url: string;
  resume: number;
  source: React.RefObject<PositionSource | null>;
}) {
  const video = useRef<HTMLVideoElement>(null);
  useEffect(() => {
    source.current = async () => {
      const v = video.current;
      return v ? { positionSec: v.currentTime, durationSec: Number.isFinite(v.duration) ? v.duration : undefined } : null;
    };
  }, [source]);
  return (
    <video
      ref={video}
      className="player"
      src={url}
      controls
      preload="metadata"
      onLoadedMetadata={(e) => {
        if (resume > 0) e.currentTarget.currentTime = resume;
      }}
    />
  );
}

interface YouTubePlayer {
  getCurrentTime(): number;
  getDuration(): number;
  destroy(): void;
}
interface VimeoPlayer {
  getCurrentTime(): Promise<number>;
  getDuration(): Promise<number>;
  setCurrentTime(seconds: number): Promise<number>;
  destroy(): Promise<void>;
}
declare global {
  interface Window {
    YT?: { Player: new (el: HTMLElement, options: object) => YouTubePlayer };
    onYouTubeIframeAPIReady?: () => void;
    Vimeo?: { Player: new (el: HTMLElement, options: object) => VimeoPlayer };
  }
}

function youTubeReady(): Promise<void> {
  if (window.YT?.Player) return Promise.resolve();
  return new Promise((resolve) => {
    const previous = window.onYouTubeIframeAPIReady;
    window.onYouTubeIframeAPIReady = () => {
      previous?.();
      resolve();
    };
    void loadScript('https://www.youtube.com/iframe_api');
  });
}

/** YouTube or Vimeo through their player APIs, so the position is known. */
function ExternalPlayer({ url, resume, source }: {
  url: string;
  resume: number;
  source: React.RefObject<PositionSource | null>;
}) {
  const host = useRef<HTMLDivElement>(null);
  const [failed, setFailed] = useState(false);
  const link = parseVideoLink(url);

  useEffect(() => {
    const el = host.current;
    if (!el) return undefined;
    let cleanup = () => {};
    let cancelled = false;
    if (link.kind === 'youtube') {
      youTubeReady().then(() => {
        if (cancelled || !window.YT) return;
        const target = document.createElement('div');
        el.appendChild(target);
        const player = new window.YT.Player(target, {
          videoId: link.id,
          playerVars: { start: Math.floor(resume), rel: 0 },
        });
        source.current = async () => ({ positionSec: player.getCurrentTime?.() ?? 0, durationSec: player.getDuration?.() });
        cleanup = () => player.destroy();
      }).catch(() => setFailed(true));
    } else if (link.kind === 'vimeo') {
      loadScript('https://player.vimeo.com/api/player.js').then(() => {
        if (cancelled || !window.Vimeo) return;
        const player = new window.Vimeo.Player(el, { id: Number(link.id), responsive: true });
        if (resume > 0) void player.setCurrentTime(resume);
        source.current = async () => ({
          positionSec: await player.getCurrentTime(),
          durationSec: await player.getDuration(),
        });
        cleanup = () => void player.destroy();
      }).catch(() => setFailed(true));
    } else {
      setFailed(true);
    }
    return () => {
      cancelled = true;
      source.current = null;
      cleanup();
      el.replaceChildren();
    };
    // the link and the resume point do not change while the page is open
  }, [url]);

  if (failed) {
    return (
      <p>
        Pleerni yuklab bo‘lmadi.{' '}
        <a href={url} target="_blank" rel="noreferrer noopener">
          Videoni yangi oynada ochish
        </a>
      </p>
    );
  }
  return <div ref={host} className="player embed" />;
}

/** Teacher view: who watched, how far, and where viewers drop off (viewers per minute). */
function Analytics({ videoId }: { videoId: string }) {
  const analytics = useQuery({
    queryKey: ['video', videoId, 'analytics'],
    queryFn: () => unwrap(api.media.GET('/api/v1/videos/{id}/analytics', { params: { path: { id: videoId } } })),
  });
  const a = analytics.data;
  return (
    <Loader loading={analytics.isLoading} error={analytics.error}>
      {a && (
        <>
          <Card title="Ko‘rish statistikasi">
            <div className="stats">
              <Stat label="Ko‘rganlar" value={`${a.viewers ?? 0}/${a.studentsInGroup ?? 0}`} />
              <Stat label="Oxirigacha ko‘rgan" value={a.completedCount ?? 0} />
              <Stat label="O‘rtacha ko‘rilgan" value={percent(a.averageWatchedPercent)} />
            </div>
            <BarChart
              label="Har daqiqada tomoshabinlar soni"
              unit="-daqiqa"
              points={(a.buckets ?? []).map((b) => ({ x: b.minute ?? 0, y: b.viewers ?? 0 }))}
            />
          </Card>
          <Card title="O‘quvchilar">
            {a.students?.length === 0 && <Empty>Guruhda o‘quvchi yo‘q</Empty>}
            <Table>
              <thead>
                <tr>
                  <th>O‘quvchi</th>
                  <th>Ko‘rilgan</th>
                  <th>Oxirgi joy</th>
                  <th>Oxirgi marta</th>
                </tr>
              </thead>
              <tbody>
                {a.students?.map((s) => (
                  <tr key={s.studentId}>
                    <td>{s.fullName}</td>
                    <td>
                      {percent(s.maxWatchedPercent ?? 0)} {s.completed && <span className="badge green">tugatgan</span>}
                    </td>
                    <td>{s.lastPositionSec ? clock(s.lastPositionSec) : '—'}</td>
                    <td>{dateTime(s.lastWatchedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </Card>
        </>
      )}
    </Loader>
  );
}

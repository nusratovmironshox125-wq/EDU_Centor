/** Small dependency-free bar chart (video drop-off: viewers per minute). */
export function BarChart({ points, label, unit }: {
  points: { x: number | string; y: number }[];
  label: string;
  unit: string;
}) {
  if (points.length === 0) return <p className="empty">Hali ma'lumot yo'q</p>;
  const max = Math.max(1, ...points.map((p) => p.y));
  const width = 100 / points.length;
  return (
    <figure className="chart">
      <svg viewBox="0 0 100 50" preserveAspectRatio="none" role="img" aria-label={label}>
        {points.map((p, i) => {
          const h = (p.y / max) * 46;
          return (
            <rect key={String(p.x)} x={i * width + width * 0.1} y={50 - h} width={width * 0.8} height={h}>
              <title>{`${p.x} ${unit}: ${p.y}`}</title>
            </rect>
          );
        })}
      </svg>
      <figcaption>
        <span>{label}</span>
        <span>
          {points[0].x}–{points[points.length - 1].x} {unit}, eng ko'pi {max}
        </span>
      </figcaption>
    </figure>
  );
}

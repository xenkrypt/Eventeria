const COLORS: Record<string, [string, string]> = {
  MUSIC: ['#d946ef', '#7e22ce'],
  TECH: ['#0ea5e9', '#4338ca'],
  COLLEGE_FEST: ['#fb923c', '#e11d48'],
  WORKSHOP: ['#10b981', '#0f766e'],
  CONFERENCE: ['#64748b', '#1e293b'],
  SPORTS: ['#84cc16', '#15803d'],
  OTHER: ['#c2410c', '#7c2d12'],
}

export function posterFallback(category: string, title: string): string {
  const [from, to] = COLORS[category] ?? COLORS.OTHER
  const initial = title.charAt(0).toUpperCase().replace(/[<>&"']/g, '')
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="800" viewBox="0 0 640 800"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${from}"/><stop offset="1" stop-color="${to}"/></linearGradient></defs><rect width="640" height="800" fill="url(#g)"/><text x="320" y="470" font-family="sans-serif" font-size="320" font-weight="700" fill="white" fill-opacity="0.75" text-anchor="middle">${initial}</text></svg>`
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`
}

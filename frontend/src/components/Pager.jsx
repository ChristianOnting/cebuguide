// Page buttons: Previous, numbered pages (with "..." gaps), Next. "page" starts at 0.
export default function Pager({ page, totalPages, onChange }) {
  if (!totalPages || totalPages <= 1) return null
  const visible = []
  for (let p = 0; p < totalPages; p += 1) {
    if (p === 0 || p === totalPages - 1 || Math.abs(p - page) <= 2) visible.push(p)
  }
  const items = []
  let previous = -1
  visible.forEach((p) => {
    if (p - previous > 1) items.push(`gap-${p}`)
    items.push(p)
    previous = p
  })

  return (
    <nav className="pager" aria-label="Pagination">
      <button className="small ghost" disabled={page <= 0} onClick={() => onChange(page - 1)}>
        Previous
      </button>
      {items.map((item) =>
        typeof item === 'string' ? (
          <span key={item}>...</span>
        ) : (
          <button
            key={item}
            className={`small ${item === page ? '' : 'ghost'}`}
            aria-current={item === page ? 'page' : undefined}
            onClick={() => onChange(item)}
          >
            {item + 1}
          </button>
        ),
      )}
      <button className="small ghost" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)}>
        Next
      </button>
    </nav>
  )
}

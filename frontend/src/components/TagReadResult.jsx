// THREAD-24: shows what was read from the tag photo: the materials found, anything the user should
// check (amber), the warnings from the backend, and the raw text in a "What we read" box.
// THREAD-25 will use the same result to fill in the form.

function formatPercent(value) {
  return `${Number.isInteger(value) ? value : value.toFixed(1)}%`
}

function ItemRow({ item }) {
  const { material, percentage, matchedText, confidence } = item
  if (confidence === 'UNKNOWN') {
    return (
      <li className="ocr-item check">
        <strong>{formatPercent(percentage)}</strong> “{matchedText}”
        <span className="ocr-flag">We don&apos;t know this one. Please choose it yourself.</span>
      </li>
    )
  }
  if (confidence === 'FUZZY') {
    return (
      <li className="ocr-item check">
        <strong>{formatPercent(percentage)}</strong> {material}
        <span className="ocr-flag">Please check this one: the tag said “{matchedText}”.</span>
      </li>
    )
  }
  return (
    <li className="ocr-item">
      <strong>{formatPercent(percentage)}</strong> {material}
      {confidence === 'ALIAS' && <span className="ocr-note"> (the tag said “{matchedText}”)</span>}
    </li>
  )
}

export default function TagReadResult({ result }) {
  const { text, items = [], total, section, warnings = [] } = result
  const found = items.length > 0

  return (
    <div className="ocr-result" role="status">
      {found ? (
        <>
          <p className="ocr-result-title">
            We found {items.length} {items.length === 1 ? 'material' : 'materials'}
            {section ? ` (${section.toLowerCase()})` : ''}:
          </p>
          <ul className="ocr-items">
            {items.map((item, i) => (
              <ItemRow key={i} item={item} />
            ))}
          </ul>
          <p className="ocr-total">Total: {formatPercent(total)}</p>
        </>
      ) : (
        <p className="ocr-result-title">We couldn&apos;t read this tag. Try another photo or enter the materials below.</p>
      )}

      {found && warnings.length > 0 && (
        <ul className="ocr-warnings" aria-label="Things to check">
          {warnings.map((w, i) => (
            <li key={i}>{w}</li>
          ))}
        </ul>
      )}

      {found && <p className="ocr-hint">Enter these in the form below. Filling it in for you is coming soon.</p>}

      <details className="ocr-raw">
        <summary>What we read</summary>
        <pre>{text?.trim() ? text.trim() : '(no text)'}</pre>
      </details>
    </div>
  )
}
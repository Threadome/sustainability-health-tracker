// THREAD-24: shows what was read from the tag photo: the materials found, anything the user should
// check (amber), and the raw text in a "What we read" box.
// THREAD-25: the same result fills in the form below, and the warnings are shown there, next to the
// rows the user needs to fix.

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
  const { text, items = [], total, section } = result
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

      {found && <p className="ocr-hint">We&apos;ve filled in the form below. Please check it before calculating.</p>}

      <details className="ocr-raw">
        <summary>What we read</summary>
        <pre>{text?.trim() ? text.trim() : '(no text)'}</pre>
      </details>
    </div>
  )
}
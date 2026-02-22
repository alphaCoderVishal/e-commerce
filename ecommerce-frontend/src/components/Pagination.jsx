export default function Pagination({ page, totalPages, onPageChange }) {
  if (totalPages <= 1) {
    return null;
  }

  const prevDisabled = page <= 0;
  const nextDisabled = page >= totalPages - 1;

  return (
    <div className="pagination">
      <button className="button ghost" onClick={() => onPageChange(page - 1)} disabled={prevDisabled}>
        Previous
      </button>
      <span>
        Page {page + 1} / {totalPages}
      </span>
      <button className="button ghost" onClick={() => onPageChange(page + 1)} disabled={nextDisabled}>
        Next
      </button>
    </div>
  );
}

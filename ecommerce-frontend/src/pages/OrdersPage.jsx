import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ordersApi } from '../api/services';
import Pagination from '../components/Pagination';
import { formatCurrency, formatDateTime, getErrorMessage } from '../utils/error';

export default function OrdersPage() {
  const [query, setQuery] = useState({ page: 0, size: 10 });
  const [result, setResult] = useState({ items: [], page: 0, size: 10, totalItems: 0, totalPages: 0 });
  const [isLoading, setIsLoading] = useState(true);
  const [status, setStatus] = useState({ type: '', message: '' });

  useEffect(() => {
    let mounted = true;
    setIsLoading(true);

    ordersApi
      .list(query)
      .then((response) => {
        if (!mounted) return;
        setResult(response);
      })
      .catch((error) => {
        if (!mounted) return;
        setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to load orders') });
      })
      .finally(() => {
        if (!mounted) return;
        setIsLoading(false);
      });

    return () => {
      mounted = false;
    };
  }, [query]);

  return (
    <section className="page reveal">
      <div className="section-head">
        <h2>Order History</h2>
        <p className="muted">Track lifecycle and payment status per order.</p>
      </div>

      {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}
      {isLoading && <div className="panel loading-panel">Loading orders...</div>}

      {!isLoading && result.items.length === 0 && <div className="panel empty-panel">No orders yet.</div>}

      {!isLoading && result.items.length > 0 && (
        <div className="panel">
          <div className="orders-list">
            {result.items.map((order) => (
              <article className="order-row" key={order.orderId}>
                <div>
                  <h3>{order.orderId}</h3>
                  <p className="muted">{formatDateTime(order.createdAt)}</p>
                </div>
                <div className="order-tags">
                  <span className="tag">{order.status}</span>
                  <span className="tag">{order.paymentStatus}</span>
                  <span className="tag">{order.paymentProvider}</span>
                </div>
                <div>
                  <strong>{formatCurrency(order.totalAmount, order.currency)}</strong>
                </div>
                <Link className="button ghost" to={`/orders/${order.orderId}`}>
                  View
                </Link>
              </article>
            ))}
          </div>
        </div>
      )}

      <Pagination
        page={result.page || 0}
        totalPages={result.totalPages || 0}
        onPageChange={(nextPage) => setQuery((prev) => ({ ...prev, page: nextPage }))}
      />
    </section>
  );
}

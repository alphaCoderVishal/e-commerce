import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ordersApi, paymentsApi } from '../api/services';
import { formatCurrency, formatDateTime, getErrorMessage } from '../utils/error';

export default function OrderDetailsPage() {
  const { orderId } = useParams();
  const [order, setOrder] = useState(null);
  const [payment, setPayment] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [status, setStatus] = useState({ type: '', message: '' });

  useEffect(() => {
    let mounted = true;
    setIsLoading(true);

    Promise.all([ordersApi.getById(orderId), paymentsApi.getOrderPayment(orderId)])
      .then(([orderResponse, paymentResponse]) => {
        if (!mounted) return;
        setOrder(orderResponse);
        setPayment(paymentResponse);
      })
      .catch((error) => {
        if (!mounted) return;
        setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to load order details') });
      })
      .finally(() => {
        if (!mounted) return;
        setIsLoading(false);
      });

    return () => {
      mounted = false;
    };
  }, [orderId]);

  return (
    <section className="page reveal">
      <div className="section-head">
        <h2>Order Details</h2>
        <p className="muted mono">{orderId}</p>
      </div>

      {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}
      {isLoading && <div className="panel loading-panel">Loading details...</div>}

      {order && (
        <>
          <div className="panel result-panel">
            <div className="result-grid">
              <p>
                <span>Status</span>
                <strong>{order.status}</strong>
              </p>
              <p>
                <span>Payment Status</span>
                <strong>{order.paymentStatus}</strong>
              </p>
              <p>
                <span>Provider</span>
                <strong>{order.paymentProvider}</strong>
              </p>
              <p>
                <span>Created</span>
                <strong>{formatDateTime(order.createdAt)}</strong>
              </p>
            </div>
          </div>

          <div className="panel">
            <h3>Line Items</h3>
            <div className="orders-list">
              {order.items.map((item) => (
                <article key={item.variantId} className="order-row">
                  <div>
                    <h4>{item.name}</h4>
                    <p className="muted mono">{item.sku}</p>
                  </div>
                  <div className="order-tags">
                    <span className="tag">Qty {item.quantity}</span>
                  </div>
                  <div>
                    <strong>{formatCurrency(item.lineTotal, order.currency)}</strong>
                  </div>
                </article>
              ))}
            </div>

            <div className="summary-item grand">
              <span>Total</span>
              <strong>{formatCurrency(order.totalAmount, order.currency)}</strong>
            </div>
          </div>

          {payment && (
            <div className="panel">
              <h3>Payment Transaction</h3>
              <div className="result-grid">
                <p>
                  <span>Transaction ID</span>
                  <strong>{payment.id}</strong>
                </p>
                <p>
                  <span>Provider Payment ID</span>
                  <strong>{payment.providerPaymentId || '--'}</strong>
                </p>
                <p>
                  <span>Status</span>
                  <strong>{payment.status}</strong>
                </p>
                <p>
                  <span>Updated</span>
                  <strong>{formatDateTime(payment.updatedAt)}</strong>
                </p>
              </div>
            </div>
          )}
        </>
      )}

      <Link className="button ghost" to="/orders">
        Back To Orders
      </Link>
    </section>
  );
}

import { useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { checkoutApi, paymentsApi } from '../api/services';
import { useCart } from '../contexts/CartContext';
import { buildIdempotencyKey, formatCurrency, getErrorMessage } from '../utils/error';

export default function CheckoutPage() {
  const navigate = useNavigate();
  const { cart, refreshCart } = useCart();
  const [provider, setProvider] = useState('STRIPE');
  const [idempotencyKey, setIdempotencyKey] = useState(() => buildIdempotencyKey('checkout'));
  const [checkoutResult, setCheckoutResult] = useState(null);
  const [status, setStatus] = useState({ type: '', message: '' });
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isWebhookPending, setIsWebhookPending] = useState(false);

  const canCheckout = useMemo(() => cart.items.length > 0 && !isSubmitting, [cart.items.length, isSubmitting]);

  async function handleCheckout(event) {
    event.preventDefault();
    setStatus({ type: '', message: '' });
    setIsSubmitting(true);

    try {
      const response = await checkoutApi.checkout({ paymentProvider: provider }, idempotencyKey);
      setCheckoutResult(response);
      await refreshCart();
      setStatus({ type: 'success', message: response.idempotentReplay ? 'Idempotent replay returned existing order.' : 'Order created. Complete payment via provider.' });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Checkout failed') });
    } finally {
      setIsSubmitting(false);
    }
  }

  async function simulateWebhook(targetStatus) {
    if (!checkoutResult) {
      return;
    }

    setIsWebhookPending(true);
    setStatus({ type: '', message: '' });

    try {
      const eventId = buildIdempotencyKey('webhook');
      const providerKey = checkoutResult.paymentProvider.toLowerCase();
      await paymentsApi.sendWebhook(providerKey, eventId, {
        providerPaymentId: checkoutResult.providerPaymentId,
        orderId: checkoutResult.order.orderId,
        status: targetStatus,
        eventType: targetStatus === 'SUCCESS' ? 'payment.succeeded' : 'payment.failed'
      });

      setStatus({ type: 'success', message: `Webhook simulated (${targetStatus}). Open order details for latest status.` });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Webhook simulation failed') });
    } finally {
      setIsWebhookPending(false);
    }
  }

  return (
    <section className="page reveal">
      <div className="section-head">
        <h2>Checkout</h2>
        <p className="muted">ACID order + inventory reservation + payment transaction kickoff.</p>
      </div>

      {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}

      {cart.items.length === 0 && !checkoutResult && (
        <div className="panel empty-panel">
          Cart is empty. <Link to="/catalog">Go back to catalog</Link>.
        </div>
      )}

      {cart.items.length > 0 && (
        <div className="two-col">
          <form className="panel form-grid" onSubmit={handleCheckout}>
            <h3>Payment Setup</h3>

            <label className="field">
              <span>Payment Provider</span>
              <select value={provider} onChange={(e) => setProvider(e.target.value)}>
                <option value="STRIPE">Stripe</option>
                <option value="RAZORPAY">Razorpay</option>
              </select>
            </label>

            <label className="field">
              <span>Idempotency Key</span>
              <input value={idempotencyKey} onChange={(e) => setIdempotencyKey(e.target.value)} />
            </label>

            <div className="row-inline">
              <button type="button" className="button ghost" onClick={() => setIdempotencyKey(buildIdempotencyKey('checkout'))}>
                Regenerate Key
              </button>
              <button className="button" disabled={!canCheckout}>
                {isSubmitting ? 'Processing...' : 'Confirm Checkout'}
              </button>
            </div>
          </form>

          <div className="panel summary-panel">
            <h3>Order Summary</h3>
            {cart.items.map((item) => (
              <div key={item.variantId} className="summary-item">
                <span>{item.name} x {item.quantity}</span>
                <strong>{formatCurrency(item.lineTotal, item.currency)}</strong>
              </div>
            ))}
            <hr />
            <div className="summary-item grand">
              <span>Total</span>
              <strong>{formatCurrency(cart.totalAmount, cart.currency)}</strong>
            </div>
          </div>
        </div>
      )}

      {checkoutResult && (
        <div className="panel result-panel reveal">
          <h3>Checkout Result</h3>
          <div className="result-grid">
            <p>
              <span>Order ID</span>
              <strong>{checkoutResult.order.orderId}</strong>
            </p>
            <p>
              <span>Order Status</span>
              <strong>{checkoutResult.order.status}</strong>
            </p>
            <p>
              <span>Payment Status</span>
              <strong>{checkoutResult.paymentStatus}</strong>
            </p>
            <p>
              <span>Provider Payment ID</span>
              <strong>{checkoutResult.providerPaymentId || '--'}</strong>
            </p>
          </div>

          <div className="row-inline">
            {checkoutResult.nextActionUrl && (
              <a className="button" href={checkoutResult.nextActionUrl} target="_blank" rel="noreferrer">
                Open Provider Checkout
              </a>
            )}

            <button className="button ghost" onClick={() => navigate(`/orders/${checkoutResult.order.orderId}`)}>
              View Order
            </button>
          </div>

          <div className="sim-box">
            <h4>Demo Webhook Simulation</h4>
            <p className="muted">Useful for portfolio demos without external payment callbacks.</p>
            <div className="row-inline">
              <button className="button" disabled={isWebhookPending} onClick={() => simulateWebhook('SUCCESS')}>
                Simulate Success
              </button>
              <button className="button ghost" disabled={isWebhookPending} onClick={() => simulateWebhook('FAILED')}>
                Simulate Failure
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}

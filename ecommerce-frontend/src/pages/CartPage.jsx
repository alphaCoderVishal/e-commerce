import { Link } from 'react-router-dom';
import { useCart } from '../contexts/CartContext';
import { formatCurrency, getErrorMessage } from '../utils/error';
import { useState } from 'react';

export default function CartPage() {
  const { cart, updateQuantity, removeItem, clearCart } = useCart();
  const [status, setStatus] = useState({ type: '', message: '' });
  const [busyVariant, setBusyVariant] = useState('');

  async function handleUpdate(item, nextQuantity) {
    if (nextQuantity < 1) return;
    setBusyVariant(item.variantId);
    setStatus({ type: '', message: '' });

    try {
      await updateQuantity(item.variantId, nextQuantity);
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to update cart item') });
    } finally {
      setBusyVariant('');
    }
  }

  async function handleRemove(variantId) {
    setBusyVariant(variantId);
    setStatus({ type: '', message: '' });

    try {
      await removeItem(variantId);
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to remove item') });
    } finally {
      setBusyVariant('');
    }
  }

  async function handleClear() {
    setStatus({ type: '', message: '' });
    try {
      await clearCart();
      setStatus({ type: 'success', message: 'Cart cleared.' });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to clear cart') });
    }
  }

  return (
    <section className="page reveal">
      <div className="section-head">
        <h2>Shopping Cart</h2>
        <p className="muted">Your Redis-backed session cart.</p>
      </div>

      {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}

      {cart.items.length === 0 && (
        <div className="panel empty-panel">
          Cart is empty. <Link to="/catalog">Browse products</Link> to add items.
        </div>
      )}

      {cart.items.length > 0 && (
        <>
          <div className="panel">
            <div className="cart-list">
              {cart.items.map((item) => (
                <article className="cart-item" key={item.variantId}>
                  <div>
                    <h3>{item.name}</h3>
                    <p className="muted mono">{item.sku}</p>
                    <p className="muted">{formatCurrency(item.unitPrice, item.currency)} each</p>
                  </div>

                  <div className="cart-actions">
                    <div className="qty-control">
                      <button onClick={() => handleUpdate(item, item.quantity - 1)} disabled={busyVariant === item.variantId}>
                        -
                      </button>
                      <input
                        type="number"
                        value={item.quantity}
                        min={1}
                        onChange={(e) => handleUpdate(item, Number(e.target.value || 1))}
                        disabled={busyVariant === item.variantId}
                      />
                      <button onClick={() => handleUpdate(item, item.quantity + 1)} disabled={busyVariant === item.variantId}>
                        +
                      </button>
                    </div>

                    <div className="line-total">{formatCurrency(item.lineTotal, item.currency)}</div>

                    <button className="button ghost" onClick={() => handleRemove(item.variantId)} disabled={busyVariant === item.variantId}>
                      Remove
                    </button>
                  </div>
                </article>
              ))}
            </div>
          </div>

          <div className="panel summary-panel">
            <div>
              <p>Total items</p>
              <strong>{cart.totalItems}</strong>
            </div>
            <div>
              <p>Grand total</p>
              <strong>{formatCurrency(cart.totalAmount, cart.currency)}</strong>
            </div>
            <div className="summary-actions">
              <button className="button ghost" onClick={handleClear}>
                Clear Cart
              </button>
              <Link className="button" to="/checkout">
                Proceed To Checkout
              </Link>
            </div>
          </div>
        </>
      )}
    </section>
  );
}

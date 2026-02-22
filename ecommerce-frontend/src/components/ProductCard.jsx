import { useMemo, useState } from 'react';
import { formatCurrency } from '../utils/error';

export default function ProductCard({ product, canAdd, onAdd }) {
  const enabledVariants = useMemo(
    () => (product.variants || []).filter((variant) => variant.enabled),
    [product.variants]
  );
  const [variantId, setVariantId] = useState(enabledVariants[0]?.variantId || '');
  const [quantity, setQuantity] = useState(1);

  const selectedVariant = enabledVariants.find((variant) => variant.variantId === variantId);

  return (
    <article className="product-card reveal">
      <div className="product-top">
        <span className="pill">{product.brand || 'Brandless'}</span>
        <span className={`status-pill ${product.active ? 'ok' : 'warn'}`}>{product.active ? 'Active' : 'Inactive'}</span>
      </div>

      <h3>{product.name}</h3>
      <p className="muted">{product.description || 'No description provided.'}</p>

      <div className="meta-row">
        {(product.categories || []).slice(0, 3).map((category) => (
          <span key={category} className="tag">
            {category}
          </span>
        ))}
      </div>

      <label className="field">
        <span>Variant</span>
        <select value={variantId} onChange={(e) => setVariantId(e.target.value)}>
          {enabledVariants.map((variant) => (
            <option key={variant.variantId} value={variant.variantId}>
              {variant.name} · {variant.sku}
            </option>
          ))}
        </select>
      </label>

      <div className="row-inline">
        <label className="field compact">
          <span>Qty</span>
          <input
            type="number"
            min={1}
            value={quantity}
            onChange={(e) => setQuantity(Math.max(1, Number(e.target.value || 1)))}
          />
        </label>

        <div className="price-block">
          <strong>{formatCurrency(selectedVariant?.price, selectedVariant?.currency || 'USD')}</strong>
          <small>{selectedVariant?.sku || '--'}</small>
        </div>
      </div>

      <button
        className="button"
        disabled={!canAdd || !selectedVariant}
        onClick={() => onAdd(selectedVariant.variantId, quantity)}
      >
        {canAdd ? 'Add To Cart' : 'Login To Purchase'}
      </button>
    </article>
  );
}

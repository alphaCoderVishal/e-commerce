import { useEffect, useState } from 'react';
import { catalogApi, inventoryApi } from '../api/services';
import { formatCurrency, getErrorMessage } from '../utils/error';

function newProductState() {
  return {
    slug: '',
    name: '',
    description: '',
    brand: '',
    category: '',
    sku: '',
    variantName: '',
    price: '',
    currency: 'USD',
    initialStock: 0
  };
}

export default function AdminPage() {
  const [productForm, setProductForm] = useState(newProductState());
  const [inventoryForm, setInventoryForm] = useState({ variantId: '', delta: 1 });
  const [products, setProducts] = useState([]);
  const [status, setStatus] = useState({ type: '', message: '' });
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function loadProducts() {
    const response = await catalogApi.list({ page: 0, size: 50 });
    setProducts(response.items || []);
  }

  useEffect(() => {
    loadProducts().catch((error) => {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to load products') });
    });
  }, []);

  async function handleCreateProduct(event) {
    event.preventDefault();
    setStatus({ type: '', message: '' });
    setIsSubmitting(true);

    try {
      const payload = {
        slug: productForm.slug,
        name: productForm.name,
        description: productForm.description,
        brand: productForm.brand,
        active: true,
        categories: productForm.category ? [productForm.category] : [],
        attributes: {},
        variants: [
          {
            sku: productForm.sku,
            name: productForm.variantName,
            price: Number(productForm.price),
            currency: productForm.currency,
            enabled: true,
            attributes: {}
          }
        ]
      };

      const created = await catalogApi.create(payload);
      const createdVariantId = created.variants?.[0]?.variantId;

      if (createdVariantId && Number(productForm.initialStock) !== 0) {
        await inventoryApi.adjust({
          variantId: createdVariantId,
          delta: Number(productForm.initialStock)
        });
      }

      setStatus({ type: 'success', message: `Product created: ${created.name}` });
      setProductForm(newProductState());
      await loadProducts();
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Product creation failed') });
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleInventoryAdjust(event) {
    event.preventDefault();
    setStatus({ type: '', message: '' });

    try {
      const response = await inventoryApi.adjust({
        variantId: inventoryForm.variantId,
        delta: Number(inventoryForm.delta)
      });
      setStatus({
        type: 'success',
        message: `Inventory updated. Available: ${response.availableQty}, Reserved: ${response.reservedQty}`
      });
      setInventoryForm({ variantId: '', delta: 1 });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Inventory update failed') });
    }
  }

  return (
    <section className="page reveal">
      <div className="section-head">
        <h2>Admin Console</h2>
        <p className="muted">Manage catalog and inventory from UI (ADMIN role required).</p>
      </div>

      {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}

      <div className="two-col">
        <form className="panel form-grid" onSubmit={handleCreateProduct}>
          <h3>Create Product + Variant</h3>

          <label className="field">
            <span>Slug</span>
            <input required value={productForm.slug} onChange={(e) => setProductForm((p) => ({ ...p, slug: e.target.value }))} />
          </label>

          <label className="field">
            <span>Product Name</span>
            <input required value={productForm.name} onChange={(e) => setProductForm((p) => ({ ...p, name: e.target.value }))} />
          </label>

          <label className="field">
            <span>Description</span>
            <textarea value={productForm.description} onChange={(e) => setProductForm((p) => ({ ...p, description: e.target.value }))} />
          </label>

          <label className="field">
            <span>Brand</span>
            <input value={productForm.brand} onChange={(e) => setProductForm((p) => ({ ...p, brand: e.target.value }))} />
          </label>

          <label className="field">
            <span>Category</span>
            <input value={productForm.category} onChange={(e) => setProductForm((p) => ({ ...p, category: e.target.value }))} />
          </label>

          <label className="field">
            <span>Variant Name</span>
            <input required value={productForm.variantName} onChange={(e) => setProductForm((p) => ({ ...p, variantName: e.target.value }))} />
          </label>

          <label className="field">
            <span>SKU</span>
            <input required value={productForm.sku} onChange={(e) => setProductForm((p) => ({ ...p, sku: e.target.value }))} />
          </label>

          <div className="row-inline">
            <label className="field compact">
              <span>Price</span>
              <input
                required
                type="number"
                min="0.01"
                step="0.01"
                value={productForm.price}
                onChange={(e) => setProductForm((p) => ({ ...p, price: e.target.value }))}
              />
            </label>

            <label className="field compact">
              <span>Currency</span>
              <input value={productForm.currency} onChange={(e) => setProductForm((p) => ({ ...p, currency: e.target.value.toUpperCase() }))} />
            </label>

            <label className="field compact">
              <span>Initial Stock</span>
              <input
                type="number"
                value={productForm.initialStock}
                onChange={(e) => setProductForm((p) => ({ ...p, initialStock: Number(e.target.value) }))}
              />
            </label>
          </div>

          <button className="button" disabled={isSubmitting}>
            {isSubmitting ? 'Creating...' : 'Create Product'}
          </button>
        </form>

        <form className="panel form-grid" onSubmit={handleInventoryAdjust}>
          <h3>Adjust Inventory</h3>
          <label className="field">
            <span>Variant ID</span>
            <input
              required
              value={inventoryForm.variantId}
              onChange={(e) => setInventoryForm((prev) => ({ ...prev, variantId: e.target.value }))}
              placeholder="Paste variant UUID"
            />
          </label>

          <label className="field">
            <span>Delta (+/-)</span>
            <input
              type="number"
              required
              value={inventoryForm.delta}
              onChange={(e) => setInventoryForm((prev) => ({ ...prev, delta: Number(e.target.value) }))}
            />
          </label>

          <button className="button">Apply Inventory Change</button>
        </form>
      </div>

      <div className="panel">
        <h3>Catalog Snapshot</h3>
        <div className="orders-list">
          {products.map((product) => (
            <article className="order-row" key={product.id}>
              <div>
                <h4>{product.name}</h4>
                <p className="muted">{product.slug}</p>
              </div>
              <div className="order-tags">
                {(product.variants || []).map((variant) => (
                  <span key={variant.variantId} className="tag mono">
                    {variant.variantId.slice(0, 8)}... · {variant.sku}
                  </span>
                ))}
              </div>
              <div>
                <strong>{formatCurrency(product.variants?.[0]?.price, product.variants?.[0]?.currency || 'USD')}</strong>
              </div>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}

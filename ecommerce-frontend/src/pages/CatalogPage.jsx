import { useEffect, useMemo, useState } from 'react';
import ProductCard from '../components/ProductCard';
import Pagination from '../components/Pagination';
import { catalogApi } from '../api/services';
import { useAuth } from '../contexts/AuthContext';
import { useCart } from '../contexts/CartContext';
import { getErrorMessage } from '../utils/error';

export default function CatalogPage() {
  const { isAuthenticated } = useAuth();
  const { addToCart } = useCart();

  const [query, setQuery] = useState({ search: '', category: '', page: 0, size: 8 });
  const [result, setResult] = useState({ items: [], page: 0, size: 8, totalItems: 0, totalPages: 0 });
  const [isLoading, setIsLoading] = useState(false);
  const [status, setStatus] = useState({ type: '', message: '' });

  useEffect(() => {
    let mounted = true;
    setIsLoading(true);

    catalogApi
      .list({
        page: query.page,
        size: query.size,
        search: query.search || undefined,
        category: query.category || undefined
      })
      .then((response) => {
        if (!mounted) return;
        setResult(response);
      })
      .catch((error) => {
        if (!mounted) return;
        setStatus({ type: 'error', message: getErrorMessage(error, 'Failed to load catalog') });
      })
      .finally(() => {
        if (!mounted) return;
        setIsLoading(false);
      });

    return () => {
      mounted = false;
    };
  }, [query]);

  async function handleAddToCart(variantId, quantity) {
    setStatus({ type: '', message: '' });
    try {
      await addToCart(variantId, quantity);
      setStatus({ type: 'success', message: 'Item added to cart.' });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Unable to add item') });
    }
  }

  const categories = useMemo(() => {
    const set = new Set();
    result.items.forEach((item) => {
      (item.categories || []).forEach((category) => set.add(category));
    });
    return Array.from(set).sort();
  }, [result.items]);

  return (
    <section className="page catalog-page">
      <div className="hero reveal">
        <div>
          <span className="hero-kicker">Modular Monolith Frontend</span>
          <h2>Catalog + Variants + Cart + Checkout</h2>
          <p>
            React UI wired to your Spring Boot backend with JWT auth, Redis cart, payment flow, and inventory reservation.
          </p>
        </div>
      </div>

      <div className="panel filters reveal">
        <label className="field">
          <span>Search by name/brand</span>
          <input
            value={query.search}
            onChange={(e) => setQuery((prev) => ({ ...prev, search: e.target.value, page: 0 }))}
            placeholder="Search products"
          />
        </label>

        <label className="field">
          <span>Category</span>
          <select
            value={query.category}
            onChange={(e) => setQuery((prev) => ({ ...prev, category: e.target.value, page: 0 }))}
          >
            <option value="">All categories</option>
            {categories.map((category) => (
              <option key={category} value={category}>
                {category}
              </option>
            ))}
          </select>
        </label>
      </div>

      {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}

      {isLoading && <div className="panel loading-panel">Loading products...</div>}

      {!isLoading && result.items.length === 0 && (
        <div className="panel empty-panel">No products found for current filters.</div>
      )}

      <div className="product-grid">
        {result.items.map((product, index) => (
          <div key={product.id} style={{ animationDelay: `${index * 50}ms` }}>
            <ProductCard product={product} canAdd={isAuthenticated} onAdd={handleAddToCart} />
          </div>
        ))}
      </div>

      <Pagination
        page={result.page || 0}
        totalPages={result.totalPages || 0}
        onPageChange={(nextPage) => setQuery((prev) => ({ ...prev, page: nextPage }))}
      />
    </section>
  );
}

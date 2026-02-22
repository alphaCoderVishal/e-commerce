import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <section className="page reveal">
      <div className="panel empty-panel">
        <h2>404</h2>
        <p className="muted">The page you requested does not exist.</p>
        <Link className="button" to="/catalog">
          Back To Catalog
        </Link>
      </div>
    </section>
  );
}

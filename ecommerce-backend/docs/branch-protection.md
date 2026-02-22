# Branch Protection and PR Policy

Apply to `main` branch:

1. Require pull request before merge.
2. Require at least 1 approving review.
3. Dismiss stale approvals on new commits.
4. Require status checks:
   - `CI / build-test`
5. Require conversation resolution before merge.
6. Require linear history (optional but recommended).
7. Restrict direct pushes to admins only (or disable entirely).

## Pull Request Checklist

- [ ] Linked issue/story and clear scope
- [ ] OpenAPI/docs updated for API changes
- [ ] Unit/integration tests added/updated
- [ ] Security implications reviewed
- [ ] Rollback plan documented

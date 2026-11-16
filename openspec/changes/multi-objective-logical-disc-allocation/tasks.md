# Tasks

## 1. Objective Metrics And Constraints

- [ ] 1.1 Define immutable allocation objective metrics for participating-disc count, final utilization, cross-disc file count, and new-disc count; verify metric validation and exclude unused candidate discs in focused domain tests.
- [ ] 1.2 Centralize hard-constraint validation for 8 MB raw block maximum, per-block 64 KB alignment, indivisible placement, capacity fit, and exact plan coverage; verify illegal plans are rejected before scoring.
- [ ] 1.3 Define versioned deterministic normalization formulas for the three objectives and verify component scores remain bounded and comparable across a fixed replay baseline.

## 2. Configurable Multi-Objective Scoring

- [ ] 2.1 Add non-negative integer basis-point weights for disc count, utilization, and cross-disc files, requiring an exact 10000 total and utilization weight greater than each secondary weight; verify valid, negative, invalid-total, and non-dominant-utilization configurations.
- [ ] 2.2 Implement exact utilization-led weighted score calculation using fixed-point precision and deterministic tie-break ordering including fewer participating discs, higher utilization, fewer cross-disc files, fewer new discs, and stable plan identity; verify fuller-plan wins, modest-utilization trade-offs, close-value ordering, ties, and repeatability.
- [ ] 2.3 Add Pareto-dominance diagnostics to candidate evaluation and verify a dominated candidate is identified without allowing diagnostic output to override configured weighted selection.
- [ ] 2.4 Integrate the objective policy with the allocation solver while preserving existing plan, locking, transaction, and post-commit event contracts; verify selected plans pass coverage and capacity checks.

## 3. Replay And Weight Sensitivity

- [ ] 3.1 Add fixed representative workloads containing varied block sizes and existing/new-disc capacities; verify identical workload snapshots are used for every weight profile.
- [ ] 3.2 Replay multiple valid utilization-led weight profiles and report profile, normalization version, participating-disc count, new-disc count, final utilization, recording-threshold-ready existing-disc count, cross-disc file count, elapsed time, search nodes/budget outcome, and deterministic plan identity; verify all fields are present.
- [ ] 3.3 Verify repeated workload/profile replays produce the same selected plan and objective metrics, and add regression cases for alignment, indivisibility, and capacity-boundary behavior.
- [ ] 3.4 Document how the higher utilization weight affects fill level, recording readiness, disc count, and cross-disc files; configure a utilization-led profile without treating utilization as an absolute rule, and verify the report distinguishes measurement from recommendation.

## 4. Integration And Acceptance

- [ ] 4.1 Wire validated objective configuration through application configuration and verify invalid configuration prevents application startup or allocation according to the established configuration policy.
- [ ] 4.2 Run focused domain tests and full reactor clean compile; verify APIs, message formats, database schema, locking, transactionality, and event publication remain unchanged.
- [ ] 4.3 Run strict OpenSpec validation and review the implementation diff for deterministic scoring, hard-constraint preservation, explicit utilization-led configuration, and absence of hidden lexicographic overrides.

## Workflow follow-up

- Review replay evidence and record the configured utilization-led profile and its observed secondary-metric trade-offs.
- Archive the change after implementation and review are complete.

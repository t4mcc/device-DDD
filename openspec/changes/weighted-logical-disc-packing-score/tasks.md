# Tasks

## 1. Scoring Inputs and Policy

- [x] 1.1 Add immutable packing capacity snapshots for existing and new discs, and verify validation of used, remaining, and effective capacity values with focused domain tests.
- [x] 1.2 Add configurable integer-basis-point weights with default 2500/6000/1500 and verify non-negative values and an exact 10000 total with unit tests.
- [x] 1.3 Implement deterministic candidate score calculation for new-disc cost, final utilization, and current-file disc count; verify the A=64 and B=92.5 comparison and ensure unselected candidate discs are excluded.

## 2. Solver and Allocation Integration

- [x] 2.1 Pass per-block aligned allocation bytes and complete existing-disc capacity snapshots into the solver; verify each block is still independently aligned and remains indivisible.
- [x] 2.2 Replace lexicographic candidate comparison with the score policy and verify cases where higher utilization outweighs single-disc placement and where fewer new discs improve a score.
- [x] 2.3 Remove unsafe disc-count pruning and implement only a provable score upper-bound pruning rule; verify bounded-search exhaustion remains distinct from capacity failure.
- [x] 2.4 Keep plan materialization after winner selection and verify only selected new discs are created and only discs receiving blocks contribute to final utilization.

## 3. Sensitivity and Integration Verification

- [x] 3.1 Add representative solver scenarios for large files composed of many blocks, small files, mixed block sizes, uneven existing capacity, near-8MB blocks, and differing block counts; verify legal allocation and expected score ordering.
- [x] 3.2 Replay representative scenarios using 20/65/15, 25/60/15, and 30/55/15 weights; document score and allocation changes and verify deterministic results for identical inputs.
- [x] 3.3 Run focused domain tests, full reactor clean compile, and strict OpenSpec validation; verify no API, message, database-schema, transaction, locking, or event-publishing contract changed.

# Design

## Context

The allocation domain already receives aligned FileBlock sizes, capacity snapshots, and a pure packing plan, while the application layer locks candidate discs and materializes only the selected plan. See `proposal.md` and `specs/multi-objective-logical-disc-allocation/spec.md` for the behavior contract. The objectives can conflict; the requested business preference is a weighted, utilization-led trade-off that favors filling discs sooner without making utilization an absolute hard rule.

## Goals / Non-Goals

**Goals:**

- Compare only legal plans that preserve per-block alignment and indivisibility.
- Express disc count, final utilization, and cross-disc file count as independently measurable objectives.
- Make trade-offs configurable and deterministic, with final utilization weighted above each secondary objective while retaining weighted-sum trade-offs rather than strict lexicographic comparison.
- Provide replay evidence so operators can select weights based on representative workloads.
- Preserve the current domain/application ownership boundaries.

**Non-Goals:**

- Do not change upstream file chunking or FileBlock creation.
- Do not optimize future files or claim global bin-packing optimality across an unknown workload.
- Do not change persistence schema, APIs, lock strategy, transaction scope, or event publication.
- Do not turn utilization into a lexicographic rule that always overrides legal secondary improvements.

## Decisions

### 1. Use three normalized objectives with explicit meanings

Each candidate will expose:

- `D`: number of distinct logical discs used by this plan, including existing and newly selected discs.
- `U`: `sum(finalUsedBytes)` divided by `sum(effectiveCapacityBytes)` over only discs participating in this plan.
- `X`: cross-disc file count for the workload being compared. For a single-file allocation, it is 0 or 1; replay workloads aggregate the count of files whose blocks span multiple discs.

The solver must not substitute the number of new discs for `D`, since minimizing total participating discs is the requested objective. New-disc count can remain a diagnostic metric, but it is not a fourth hidden objective.

Alternative considered: keep the existing new-disc score as the primary disc objective. Rejected because the stated goal is minimizing logical-disc usage, which is not equivalent to minimizing newly created discs when existing candidate discs differ.

### 2. Use utilization-led configurable basis-point weights

Represent weights as non-negative integer basis points that sum exactly to 10000. The weighted score combines normalized scores for lower `D`, higher `U`, and lower `X`, with `wU > wD` and `wU > wX`. This makes a demonstrably fuller legal plan able to beat a lower-utilization plan that uses fewer discs, while still allowing secondary objectives to win when the utilization difference is modest.

The exact ratio remains configurable. The default profile will be explicitly documented as utilization-led and can be adjusted from replay evidence; implementation is not blocked on a separate approval workflow. The profile must still satisfy `wU > wD` and `wU > wX`.

Alternative considered: hard-code equal thirds. Rejected because the stated operational goal is to fill discs quickly for recording, so utilization must have the highest weight.

### 3. Normalize metrics against the compared workload

For one-file planning, use bounded score functions so lower disc count and lower cross-disc state map to higher scores, while utilization is a ratio in `[0, 1]`. For replay comparisons, normalize count objectives against a fixed workload baseline shared by all compared weight profiles. Do not normalize each candidate set independently, because adding a candidate could then change the meaning of existing scores.

The normalization constants and formulas must be explicit in the score policy and replay report, and must be versioned if changed. Utilization comparisons use fixed-point basis units with a documented scale, so close values have deterministic ordering.

Alternative considered: compare a Pareto frontier only, without a final score. Rejected for production selection because a non-dominated frontier still requires a deterministic policy to choose one plan. Pareto analysis may remain a diagnostic view in replay reports.

### 4. Use deterministic exact comparisons and tie-breaks

Use integer/fixed-point or decimal arithmetic for normalized values and weighted comparisons; avoid binary floating-point ordering. On equal scores, compare in a documented stable sequence: fewer participating discs, higher final utilization, fewer cross-disc files, fewer newly created discs, then lexicographic stable disc and block-index order. This makes repeated runs with identical ordered inputs produce identical plans. The comparison remains a weighted sum; utilization is not an absolute lexicographic gate.

Alternative considered: rely on search traversal order to break ties. Rejected because traversal refactors could silently change allocations.

### 5. Keep hard constraints outside objective scoring

Validate raw block size, independently aligned allocation bytes, indivisible placement, total plan coverage, and per-disc writable capacity before scoring. Illegal plans are excluded rather than receiving a penalty, so no weight setting can authorize a capacity violation.

### 6. Separate single-file choice from workload-level cross-disc measurement

The production solver chooses a legal plan for the current file and scores whether that file crosses discs. Historical or synthetic multi-file replay reports aggregate cross-disc file counts over a fixed workload. The production allocator must not pretend that a single-file decision can globally minimize future cross-disc files.

### 7. Replay utilization and recording readiness

Use identical representative block/capacity workloads across candidate utilization-led weight profiles. Record the profile, normalization version, used-disc count, new-disc count, final utilization, existing discs reaching recording readiness, cross-disc file count, elapsed time, search nodes/budget outcome, and deterministic plan identity. Compare both objective trade-offs and search cost; the report must distinguish utilization improvement from any secondary-metric degradation.

## Risks / Trade-offs

- **[Risk]** Objective normalization can dominate the outcome as much as the weights. → **Mitigation:** define formulas explicitly, use fixed workload baselines, and include component scores in replay output.
- **[Risk]** A weighted sum can prefer a dominated plan if score scales are poorly chosen. → **Mitigation:** test Pareto dominance invariants and include a Pareto diagnostic in replay evaluation.
- **[Risk]** More objectives can expand solver search and exceed the current node budget. → **Mitigation:** benchmark search nodes and elapsed time, preserve explicit budget failure, and optimize only with proven score upper bounds.
- **[Risk]** Cross-disc count is discontinuous for single-file decisions. → **Mitigation:** define its single-file score separately and aggregate only in multi-file replay workloads.
- **[Risk]** The exact numeric ratio may over-favor utilization and increase disc or cross-disc counts. → **Mitigation:** keep the profile configurable, report all component metrics and recording-readiness counts, and compare degradation against an explicit acceptance range.

## Migration Plan

1. Add an objective result model and validated basis-point configuration while preserving the existing solver input and plan contracts.
2. Implement deterministic objective normalization, scoring, and tie-breaking behind the allocation strategy.
3. Add unit tests for metric calculation, hard-constraint filtering, dominance diagnostics, and stable tie behavior.
4. Add replay workloads and compare several utilization-led weight profiles; document results and configure the selected profile together with its measured trade-offs.
5. Wire the approved profile through application configuration and retain a rollback option to the current allocation policy.

No data migration is required. Rollback is performed by restoring the previous strategy/configuration; persisted block locations and logical-disc capacity data remain unchanged.

## Open Questions

- What representative production workload sample is available for replay beyond synthetic test scenarios?

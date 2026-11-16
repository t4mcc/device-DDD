# Design

## Context

The current allocation service already owns candidate logical-disc selection, plan materialization, persistence, locking, and post-commit event publication. The weighted packing solver accepts independently aligned block sizes and logical-disc capacity snapshots, but every allocation currently reaches the expensive search path. See `proposal.md` and `specs/logical-disc-allocation-strategy/spec.md` for the behavior contract.

## Goals / Non-Goals

**Goals:**

- Add a deterministic fast path before weighted search.
- Make path selection depend on aligned allocation bytes rather than raw file bytes.
- Prefer filling an existing disc completely when the whole file fits on one disc.
- Give below-threshold files a bounded greedy cross-disc fallback.
- Keep large-file optimization and existing orchestration boundaries intact.
- Make the threshold injectable so representative threshold comparisons can be replayed.

**Non-Goals:**

- Do not replace or retune the weighted score formulas in the existing solver.
- Do not solve a global multi-file packing problem or predict future file placement.
- Do not change logical-disc lifecycle, database schema, public APIs, transaction boundaries, locks, or event contracts.
- Do not merge FileBlocks or relax the 8 MB and 64 KB constraints.

## Decisions

### 1. Put path selection before solver invocation

The allocation service will calculate aligned block sizes once, derive their checked total, and first attempt a complete placement on one existing eligible disc. This avoids both threshold classification and solver startup for the common case. A separate orchestration decision is preferable to embedding fast-path rules inside the branch-and-bound solver, because the solver remains focused on complex cross-disc optimization.

Alternative considered: always call the solver and let it discover a one-disc plan. Rejected because it spends search budget on a case with a direct deterministic answer and makes threshold behavior impossible to observe.

### 2. Rank single-disc candidates by projected utilization

For each candidate disc, the projected utilization uses its current used bytes plus the total aligned file allocation divided by that disc's effective capacity. The candidate list is filtered by remaining capacity first, then ordered by projected utilization descending and stable disc identity/order ascending.

Alternative considered: choose the largest remaining capacity. Rejected because it leaves already-used discs less full and does not implement the requested utilization objective.

### 3. Use a configurable threshold value object

Introduce a positive threshold configuration with a default of 1 GiB. The value object validates overflow-safe byte values and is passed into the allocation strategy rather than read from domain infrastructure. Application configuration supplies the value; the domain remains free of Spring and repository access.

Alternative considered: hard-code 1 GiB in the service. Rejected because threshold selection is explicitly subject to workload evaluation and tuning.

### 4. Define deterministic small-file greedy placement

When no single existing disc fits and the aligned total is below the threshold, sort blocks by aligned size descending, then original block index ascending. For each block, choose an eligible already-used or existing disc that can fit it, ranking by smallest post-placement remaining capacity, then stable disc order. Only after all existing/selected capacity is exhausted is a new disc opened for the current block; new-disc placement uses the same deterministic order and may receive subsequent blocks.

This is intentionally a local greedy policy. It avoids a full combinatorial search while retaining existing capacity as the first fallback. A new disc is not created merely because the whole file does not fit on one disc.

Alternative considered: create one new disc for every small file that lacks a single-disc fit. Rejected because it can strand usable space across existing discs and contradicts the capacity-reuse goal.

### 5. Keep large-file scoring isolated

After the fast single-disc check, files at or above the threshold will be converted to the existing solver input: independently aligned block sizes plus complete capacity snapshots. The solver remains responsible for weighted candidate scoring and legal cross-disc search. The strategy selector must not duplicate `Sd`, `Su`, or `Sc` calculations.

Alternative considered: use weighted scoring for all cross-disc fallbacks. Rejected because small-file latency and predictable behavior are more important than marginal global optimization in that path.

### 6. Preserve application-owned materialization

Fast plans and solver plans use the same plan representation. New discs are represented as plan entries and are materialized only after the winning plan is selected, within the existing transaction and lock scope. The strategy component returns a pure plan and does not access repositories, publish events, or call external SDKs.

### 7. Evaluate thresholds with replayable scenarios

Add a focused benchmark/replay fixture or test harness using the same representative workloads for 256 MiB, 512 MiB, 1 GiB, and 2 GiB. Record elapsed allocation time, aggregate effective-capacity utilization, and files involving more than one disc. The default remains 1 GiB until measured results justify changing it.

## Risks / Trade-offs

- **[Risk]** Greedy small-file placement can be locally suboptimal for future files. → **Mitigation:** limit it to below-threshold files, preserve deterministic ordering, and evaluate representative workloads before changing the threshold or policy.
- **[Risk]** A single-disc shortcut can favor a nearly full disc in ways that affect future capacity. → **Mitigation:** this is the explicit projected-utilization rule; expose threshold and collect utilization/cross-disc measurements for tuning.
- **[Risk]** Recomputing aligned sizes in multiple layers could produce inconsistent plans. → **Mitigation:** calculate once at the allocation boundary and pass the aligned list through both fast and solver paths.
- **[Risk]** Threshold configuration outside the domain could be invalid or overflow. → **Mitigation:** validate positive values at the configuration/value-object boundary and use checked arithmetic for total aligned bytes.
- **[Risk]** New fast paths could bypass existing transactional or event behavior. → **Mitigation:** reuse the existing plan materialization and application orchestration, with tests asserting delayed creation and post-commit publication boundaries.

## Migration Plan

1. Add the strategy selector and threshold configuration with the default set to 1 GiB.
2. Route current allocation input through aligned-size calculation and the single-disc fast check.
3. Add small-file greedy fallback and delegate only large-file misses to the weighted solver.
4. Run focused domain/application tests and threshold replay scenarios.
5. Deploy with the default threshold; adjust configuration only after comparing the recorded workload metrics.

Rollback consists of disabling the strategy selector configuration or reverting the application wiring; no database migration or data conversion is required because all paths emit the existing allocation plan format.

## Open Questions

None. The threshold default, tie-breaking, and small-file greedy fallback are specified for this change; later tuning can change configuration or a separately proposed policy change without changing the allocation contract.

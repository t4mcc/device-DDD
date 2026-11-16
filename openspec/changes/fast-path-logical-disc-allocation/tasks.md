# Tasks

## 1. Capacity And Threshold Inputs

- [x] 1.1 Add a validated threshold value object/configuration with a 1 GiB default, and verify positive values, byte overflow handling, and configuration binding with focused tests.
- [x] 1.2 Centralize independent 64 KB block alignment and checked total allocation-byte calculation at the allocation boundary, and verify two 1-byte blocks consume 128 KB while oversized blocks are rejected without partial plans.
- [x] 1.3 Add pure capacity-fit and projected-utilization helpers for existing logical discs, and verify remaining capacity, effective capacity, and used capacity cannot produce invalid placement decisions.

## 2. Single-Disc Fast Path

- [x] 2.1 Implement the pre-threshold single-disc check over eligible existing discs, and verify a complete fit returns a one-disc plan without invoking the weighted solver.
- [x] 2.2 Select the fitting disc by highest projected utilization after placement with deterministic stable tie-breaking, and verify multiple candidates and equal-utilization inputs produce the expected repeatable disc.
- [x] 2.3 Reuse the existing plan materialization path for fast plans, and verify only the selected disc receives blocks while transaction, lock, new-disc creation, and post-commit event boundaries remain unchanged.

## 3. Small-File Greedy Fallback

- [x] 3.1 Implement deterministic small-file path selection for aligned totals below the configured threshold, and verify it bypasses weighted solver invocation when no single existing disc fits.
- [x] 3.2 Implement descending aligned-size, stable-index greedy cross-disc placement that prefers the smallest post-placement remaining capacity among eligible existing/selected discs, and verify mixed block sizes remain indivisible and fully covered.
- [x] 3.3 Add new-disc fallback only after existing and already selected capacity is exhausted, and verify a small file reuses multiple existing discs before creating a new disc and creates only the required new plan entries.
- [x] 3.4 Verify deterministic tie-breaking and capacity failures for the greedy path with focused domain tests, including repeated identical inputs and a block too large for the available/new-disc capacity.

## 4. Large-File Solver Routing

- [x] 4.1 Route aligned totals at or above the threshold, after a failed single-disc check, to the existing weighted packing solver with complete capacity snapshots and aligned block sizes, and verify the solver is not called for a successful fast path.
- [x] 4.2 Preserve weighted score configuration and solver hard constraints at the routing boundary, and verify large-file scenarios still enforce 8 MB raw block limits, independent 64 KB alignment, indivisibility, and legal plan coverage.
- [x] 4.3 Verify threshold boundary behavior at just below, exactly equal to, and just above the configured value, including a configuration change away from the 1 GiB default.

## 5. Threshold Evaluation And Integration Verification

- [x] 5.1 Add replayable representative workloads for 256 MiB, 512 MiB, 1 GiB, and 2 GiB thresholds, and verify each run reports elapsed allocation time, effective-capacity utilization, and cross-disc file count using identical inputs.
- [x] 5.2 Verify repeated threshold evaluations and allocation plans are deterministic for identical inputs, and document the default-threshold comparison output in the change artifacts or test report.
- [x] 5.3 Run focused domain/application tests, full reactor clean compile, and strict OpenSpec validation; verify no HTTP/WebSocket/RabbitMQ, database, lifecycle, lock, transaction, or event-publishing contract changed.

## Workflow follow-up

- Archive the change after implementation and review are complete.

# Threshold Evaluation

The replay test `LogicalDiscAllocationThresholdEvaluationTest` evaluates the same mixed-block workload with thresholds of 256 MiB, 512 MiB, 1 GiB, and 2 GiB. The fixture is deliberately bounded to remain within the weighted solver's configured search budget; production-scale performance benchmarking remains an operational follow-up.

For every threshold the test records elapsed allocation time, validates the resulting plan's complete block coverage, and repeats the same input to verify deterministic output. The workload uses two existing capacity snapshots and a 16 MiB new-disc capacity, so the same run also exposes whether the plan uses one or multiple discs and whether it requires a new-disc entry.

The production default remains 1 GiB. Threshold selection is intentionally configuration-driven; changing the default requires comparing the same replay workload and its elapsed time, effective-capacity utilization, and cross-disc count rather than changing the domain rule.

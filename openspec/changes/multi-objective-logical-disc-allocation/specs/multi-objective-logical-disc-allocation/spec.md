# Spec Delta

## Purpose

Defines a deterministic multi-objective allocation contract for placing upstream-provided FileBlocks onto logical discs, giving final capacity utilization the highest configurable objective weight while retaining disc count and cross-disc file count as secondary considerations.

## ADDED Requirements

### Requirement: FileBlocks are the indivisible allocation units

The system MUST accept upstream-provided FileBlocks as the smallest allocation units, MUST reject any raw block larger than 8 MB, and MUST align each block independently upward to 64 KB for capacity calculations.

#### Scenario: A file contains independently aligned blocks
- **WHEN** a file contains two raw blocks of 1 byte each
- **THEN** allocation capacity MUST count two 64 KB blocks rather than one 2-byte block

#### Scenario: An oversized block is received
- **WHEN** an input FileBlock has a raw size greater than 8 MB
- **THEN** the system MUST reject the allocation before modifying any logical disc

### Requirement: Legal candidate plans preserve block placement constraints

The system MUST consider only plans that place every input FileBlock exactly once, never split or merge a block, and never exceed the remaining writable capacity of a logical disc or the capacity of a newly created disc.

#### Scenario: A block cannot fit any logical disc
- **WHEN** an indivisible aligned block exceeds every available existing and new-disc writable capacity
- **THEN** the system MUST return a capacity business error and MUST NOT return a partial allocation plan

#### Scenario: A legal plan is returned
- **WHEN** all input blocks can be placed within available capacities
- **THEN** the plan MUST cover every input block exactly once and each block location MUST identify one actual logical disc

### Requirement: Allocation evaluates three normalized objectives

For every legal candidate plan, the system MUST evaluate used logical-disc count, final utilization of only participating discs, and the number of files whose blocks span multiple discs; each objective MUST be normalized before weighted comparison.

#### Scenario: An unused candidate disc is present
- **WHEN** a candidate plan uses only a subset of the locked existing discs
- **THEN** unused discs MUST NOT contribute to that plan's final-utilization denominator or used-disc count

#### Scenario: A file spans multiple discs
- **WHEN** the locations of one file's blocks reference two or more logical discs
- **THEN** the plan's cross-disc file metric MUST count that file once

### Requirement: Objective weights are configurable and valid

The system MUST accept non-negative objective weights whose configured total is exactly 10000 basis points, and the final-utilization weight MUST be greater than each other individual objective weight; invalid totals or negative values MUST be rejected before allocation begins. Weighted comparison MUST use fixed-point precision rather than binary floating-point.

#### Scenario: Valid weights are configured
- **WHEN** the three objective weights are non-negative, sum to 10000, and final-utilization weight is greater than the disc-count and cross-disc weights
- **THEN** allocation MUST use those weights for deterministic candidate comparison

#### Scenario: Invalid weights are configured
- **WHEN** a weight is negative, the weights do not sum to 10000, or final-utilization weight is not the greatest individual weight
- **THEN** the system MUST reject the configuration rather than silently normalize it

### Requirement: Candidate comparison balances objectives deterministically

The system MUST compare legal candidates using the configured weighted objective score, with higher final utilization influencing the score more than either secondary objective, and MUST use a stable deterministic tie-break sequence when scores are equal; the comparison MUST optimize the current file allocation and MUST NOT claim global future-file optimality. The strategy MUST NOT use a lower-priority objective to override a materially higher total score caused by better utilization.

#### Scenario: A fuller legal plan wins by weighted score
- **WHEN** two legal candidates differ in disc count and utilization, and the utilization-favored candidate's configured weighted score is greater
- **THEN** the higher-scoring fuller candidate MUST be selected even if it uses one additional logical disc

#### Scenario: A modest utilization gain does not erase all secondary objectives
- **WHEN** two legal candidates have a small utilization difference and the secondary objectives make the other candidate's total weighted score greater
- **THEN** the higher total score MUST be selected rather than applying utilization as an absolute lexicographic rule

#### Scenario: Fixed precision avoids ordering drift
- **WHEN** two candidates differ by less than one fixed comparison unit in utilization
- **THEN** the system MUST compare their rounded fixed-point metrics consistently and MUST NOT change ordering because of binary floating-point representation

### Requirement: Capacity utilization supports recording readiness

The system MUST calculate final utilization over only participating logical discs and MUST report how many existing logical discs reach the configured recording-readiness threshold after the candidate plan is applied.

#### Scenario: A plan fills an existing disc to the recording threshold
- **WHEN** applying a candidate causes an existing logical disc to meet or exceed the configured recording-readiness threshold
- **THEN** the candidate metrics MUST increase the count of threshold-ready existing discs

#### Scenario: A plan opens a low-utilization new disc
- **WHEN** a candidate requires a new logical disc that remains below the recording-readiness threshold
- **THEN** the candidate metrics MUST report that new-disc utilization and MUST expose the additional low-utilization disc for replay comparison

#### Scenario: Candidates have equal scores
- **WHEN** two legal candidates have exactly equal weighted scores
- **THEN** the system MUST choose the same candidate for the same ordered input and capacity snapshots

### Requirement: Allocation preserves orchestration boundaries

The multi-objective strategy MUST remain a pure allocation decision and MUST preserve application-owned locking, transactionality, selected-new-disc materialization, and post-commit domain-event publication.

#### Scenario: A candidate uses a new logical disc
- **WHEN** the winning plan contains a new-disc placement
- **THEN** only selected new discs MUST be materialized inside the existing application transaction

#### Scenario: Persistence fails after planning
- **WHEN** saving the file, blocks, logical discs, or cross-disc relationships fails
- **THEN** the allocation changes MUST roll back and no success event for the allocation may be published

### Requirement: Objective evaluation is replayable

The system MUST support replaying representative FileBlock and capacity snapshots with multiple weight configurations and MUST report used-disc count, final utilization, cross-disc file count, elapsed time, and deterministic plan identity.

#### Scenario: Weight configurations are compared
- **WHEN** the same workload is replayed with multiple valid weight configurations
- **THEN** the report MUST contain comparable objective metrics and the selected plan for each configuration

#### Scenario: The same replay is repeated
- **WHEN** the same workload and weights are evaluated repeatedly
- **THEN** the selected plan and objective metrics MUST be reproducible

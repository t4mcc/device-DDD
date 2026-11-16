# Spec Delta

## Purpose

Defines deterministic allocation paths for a file based on independently aligned block capacity and existing-disc fit. It keeps straightforward placements out of complex search while preserving legal block placement and predictable fallback behavior.

## ADDED Requirements

### Requirement: Allocation size uses independently aligned blocks

The system MUST determine the allocation size of a file by aligning each FileBlock independently to 64 KB and summing those aligned sizes; blocks remain indivisible and subject to the existing 8 MB raw-size limit.

#### Scenario: Multiple small blocks are independently aligned
- **WHEN** a file contains two FileBlocks of 1 byte each
- **THEN** its allocation size for path selection MUST be 128 KB

#### Scenario: Block exceeds the supported size
- **WHEN** any FileBlock exceeds the existing maximum raw size
- **THEN** the allocation MUST be rejected before a partial plan is returned

### Requirement: Existing single-disc fit is checked first

Before applying the file-size threshold or invoking a cross-disc strategy, the system MUST check whether the complete aligned block set can fit on one existing eligible logical disc, preserving each block as an indivisible unit.

#### Scenario: One existing disc can contain every block
- **WHEN** at least one eligible existing logical disc can contain all aligned blocks
- **THEN** the system MUST return a plan using exactly one existing disc without invoking the weighted packing solver

#### Scenario: No existing disc can contain the complete file
- **WHEN** no eligible existing logical disc can contain all aligned blocks
- **THEN** the system MUST continue to the configured size-based fallback strategy

### Requirement: Choose the fullest eligible single disc

When multiple existing logical discs can contain all aligned blocks, the system MUST choose the disc with the highest projected utilization after allocation; ties MUST be resolved deterministically by stable disc ordering.

#### Scenario: Multiple existing discs fit
- **WHEN** two eligible discs can contain the file and one has higher projected utilization after placement
- **THEN** the system MUST allocate the file to the disc with higher projected utilization

#### Scenario: Projected utilization ties
- **WHEN** multiple eligible discs have equal projected utilization after placement
- **THEN** the system MUST select the same disc consistently for the same ordered input

### Requirement: Small files use configurable fast allocation

The system MUST compare total independently aligned allocation bytes against a configurable small-file threshold, initially 1 GiB, and MUST NOT invoke the weighted packing solver for a file below that threshold when no single existing disc fits.

#### Scenario: File is below the configured threshold
- **WHEN** aligned allocation bytes are below the configured threshold and no existing disc fits the complete file
- **THEN** the system MUST use the small-file greedy cross-disc strategy without invoking the weighted packing solver

#### Scenario: File equals or exceeds the threshold
- **WHEN** aligned allocation bytes equal or exceed the configured threshold and no existing disc fits the complete file
- **THEN** the system MUST use the large-file weighted packing strategy

#### Scenario: Threshold is changed
- **WHEN** the configured threshold changes from its initial 1 GiB value
- **THEN** path selection MUST use the new value without changing block alignment or capacity constraints

### Requirement: Small-file fallback greedily uses existing capacity

When a small file has no single-disc fit, the system MUST place indivisible blocks across existing eligible discs using a deterministic greedy policy before creating new discs, and MUST create new discs only when remaining blocks cannot fit on any existing or already selected disc.

#### Scenario: Small file requires multiple discs
- **WHEN** no existing disc can hold the whole file but all blocks can be placed across available existing capacity
- **THEN** the system MUST allocate blocks across those existing discs without creating a new disc

#### Scenario: Existing capacity is insufficient
- **WHEN** at least one block cannot fit any existing or already selected disc
- **THEN** the system MUST place that block on a newly created eligible disc while preserving all block and capacity constraints

#### Scenario: Greedy choice ties
- **WHEN** multiple legal greedy placements have equal priority
- **THEN** the system MUST resolve the choice deterministically

### Requirement: Large-file fallback uses weighted packing

When no existing single-disc fit exists and aligned allocation bytes meet or exceed the configured threshold, the system MUST pass the file to the weighted packing strategy, preserving its configured score weights and existing hard constraints.

#### Scenario: Large file needs cross-disc optimization
- **WHEN** a file at or above the threshold cannot fit on one existing disc
- **THEN** the system MUST evaluate legal cross-disc plans using the weighted score of new-disc cost, final utilization, and file-disc count

#### Scenario: Large file has a single existing-disc fit
- **WHEN** the file meets the threshold but the initial single-disc check succeeds
- **THEN** the system MUST use the single-disc fast plan and MUST NOT invoke weighted search

### Requirement: Allocation paths preserve orchestration boundaries

All allocation paths MUST preserve per-device locking, transactional persistence, delayed materialization of selected new discs, and publication of domain events only after commit.

#### Scenario: A plan selects new discs
- **WHEN** any fast or optimized allocation plan requires new discs
- **THEN** only selected new discs MUST be materialized within the existing application transaction

#### Scenario: Allocation transaction completes
- **WHEN** allocation state is committed
- **THEN** domain events MUST be published only after commit, and no allocation path may publish events directly

### Requirement: Threshold evaluation is reproducible

The system MUST provide representative evaluation of 256 MiB, 512 MiB, 1 GiB, and 2 GiB thresholds using allocation duration, logical-disc utilization, and cross-disc file count as comparison measures.

#### Scenario: Candidate thresholds are compared
- **WHEN** representative allocation scenarios are evaluated
- **THEN** results MUST include all four candidate thresholds and the same workload inputs for each threshold

#### Scenario: Repeated evaluation uses the same workload
- **WHEN** the same workload is evaluated more than once with the same threshold and inputs
- **THEN** the resulting allocation plans and measured scenario set MUST be reproducible

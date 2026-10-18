## ADDED Requirements

### Requirement: Layered diagram decomposition

The documentation SHALL decompose the single event-storming model into separate PlantUML files by architectural layer: a domain model diagram, an application orchestration diagram, and a read model diagram. Each file MUST carry exactly one layer's concern.

#### Scenario: Three layer files exist

- **WHEN** the split is complete
- **THEN** `docs/领域模型图.puml`, `docs/应用编排图.puml`, and `docs/读模型图.puml` each exist
- **AND** each renders independently with PlantUML

#### Scenario: Single-layer containment

- **WHEN** inspecting any one of the three layer files
- **THEN** it contains only elements belonging to its declared layer
- **AND** it does not embed another layer's textual element definitions

### Requirement: Domain model diagram purity

The domain model diagram SHALL contain only domain-layer elements: aggregates, value objects, domain events, and domain invariants. It MUST NOT contain any application-orchestration elements (Saga, Policy, Dispatcher) or read-model projections.

#### Scenario: No application elements in domain diagram

- **WHEN** scanning `docs/领域模型图.puml`
- **THEN** no `Saga`, `Policy`, `TaskDispatcher`, or `AlarmService` element is defined
- **AND** no read-model projection (TaskStatusView, DriveView, DrumView, RobotArmView, MagazineView, DiscLocationView, AlarmView) is defined

#### Scenario: Domain events stay in domain diagram

- **WHEN** inspecting `docs/领域模型图.puml`
- **THEN** all domain events (e.g. `BurnStarted`, `DiscPicked`, `TaskCompleted`) are present
- **AND** each event is shown as published by its owning aggregate

#### Scenario: Invariants documented

- **WHEN** inspecting `docs/领域模型图.puml`
- **THEN** domain invariant rules (single-disc limit, column alignment, software mutual exclusion, tray/magazine preconditions, home-location separation, slot uniqueness) are documented on the relevant aggregates

### Requirement: Application orchestration diagram isolation

The application orchestration diagram SHALL contain only application-layer elements: `TaskDispatcher`, task Sagas (`BurnSaga`, `ScanSaga`, `MigrateSaga`, `MoveSaga`), policies (`ExplicitResourcePolicy`, `ResourceDiscoveryPolicy`, `HardwareFactPolicy`, `StateSyncPolicy`, `CompensationPolicy`), and `AlarmService`. It MUST reference domain events by name rather than redefining them.

#### Scenario: Orchestration elements present

- **WHEN** inspecting `docs/应用编排图.puml`
- **THEN** TaskDispatcher, all four task Sagas, all five policies, and AlarmService are present
- **AND** their "consume event → dispatch command" relationships are shown

#### Scenario: Events referenced, not redefined

- **WHEN** the orchestration diagram references a domain event
- **THEN** it uses the event name as a reference (e.g. a link or note)
- **AND** it does not define the event's aggregate ownership or fields

#### Scenario: No aggregates redefined

- **WHEN** scanning `docs/应用编排图.puml`
- **THEN** no aggregate (Device, RobotArm, Magazine, Drive, Disc, Task) is redefined as an element with its state fields

### Requirement: Read model diagram isolation

The read model diagram SHALL contain only read-model projections and the source events that feed them. It MUST NOT contain command definitions, Saga orchestration, or aggregate state definitions.

#### Scenario: All projections listed

- **WHEN** inspecting `docs/读模型图.puml`
- **THEN** the six ledgers (TaskStatusView, DriveLedgerView, DrumView, RobotArmView, MagazineView, DiscLocationView) and AlarmView are present
- **AND** the events feeding each projection are shown

### Requirement: Overview entry point

The documentation SHALL provide an overview/index entry that presents the whole-system view and references the three layered diagrams, so readers have a single starting point after the monolith is split.

#### Scenario: Overview references all layers

- **WHEN** a reader opens the overview entry (`docs/设备建模总览.puml` or a docs index)
- **THEN** it links to or includes the domain, orchestration, and read model diagrams
- **AND** it describes each layer's responsibility in one line

### Requirement: Shared style library reuse

All layered diagrams SHALL reuse the existing event-storming style library `docs/lib_eventstorming.puml` via a single `!include` reference, and MUST NOT duplicate style macro definitions.

#### Scenario: Single include per file

- **WHEN** inspecting any layered diagram
- **THEN** it includes `lib_eventstorming.puml`
- **AND** it does not redeclare the shared macros (Person, System, Command, DomainEvent, Aggregate, etc.)

### Requirement: Single source of truth after migration

After content migration, the original monolithic diagram SHALL be removed or archived so that no two files define the same element, preventing divergence.

#### Scenario: Monolith retired

- **WHEN** the migration is verified complete
- **THEN** `docs/设备建模图.puml` no longer exists as an active source (removed or moved to an archive location)
- **AND** every element from the original appears in exactly one layered diagram

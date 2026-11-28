# Dependency Updates & Codebase Restructuring Plan

Update all project dependencies to their latest stable versions and reorganize the codebase into a clean, feature-layered package structure.

## User Review Required

> [!IMPORTANT]
> - Package paths of Kotlin files will change due to restructuring. All references and imports will be updated accordingly.
> - Dependencies will be bumped to the latest stable versions.

## Proposed Changes

### Build Configuration (`build.gradle.kts`, `app/build.gradle.kts`)
- Update AGP, Kotlin, KSP, Compose BOM, Room, Lifecycle, Activity Compose, and other libraries to latest stable versions.

### Data Layer (`com.example.motomandados.data`)
- Reorganize into subpackages:
  - `data/local/`: `AppDatabase.kt`, `PedidoDao.kt`
  - `data/model/`: `Pedido.kt`
  - `data/repository/`: `PedidoRepository.kt`

### UI / Presentation Layer (`com.example.motomandados.ui`)
- Reorganize into subpackages:
  - `ui/activity/`: `MainActivity.kt`, `AdminActivity.kt`, `RepartidorActivity.kt`, `NuevoPedidoActivity.kt`
  - `ui/admin/`: `AdminScreen.kt`, `AdminViewModel.kt`, `NuevoPedidoScreen.kt`, `NuevoPedidoViewModel.kt`
  - `ui/common/`: `Componentes.kt`, `ActivityExt.kt`, `ViewModelFactory.kt`
  - `ui/home/`: `InicioScreen.kt`
  - `ui/repartidor/`: `RepartidorScreen.kt`, `RepartidorViewModel.kt`
  - `ui/theme/`: `Theme.kt`

## Verification Plan

### Automated Tests
- Run `./gradlew app:assembleDebug` to verify compilation and packaging after dependency updates and file moves.

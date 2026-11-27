# ARCHITECTURE — Adeel PDF

Adeel PDF follows modern Android architectural guidelines using Clean Architecture and MVVM principles.

```mermaid
graph TD
    UI[Jetpack Compose UI / Feature Screens] --> ViewModel[Hilt ViewModel]
    ViewModel --> Repository[File / Tool Repository]
    Repository --> Engine[PDF Processing Engine - PDFBox / PdfRenderer]
    Repository --> WorkManager[Hilt WorkManager Runner]
    Repository --> Room[Room Database - History]
    Repository --> DataStore[DataStore - User Preferences]
```

## Layers & Packages
- `com.adeelit.pdf`:
  - `core/designsystem`: Brand colors, typography, theme, and 15 shared UI components.
  - `core/common`: Shared utilities and result wrappers.
  - `core/files`: File copying, validation, and storage saving via MediaStore.
  - `core/pdf`: PDFBox / PdfRenderer wrapper engines per tool.
  - `core/work`: WorkManager background job runner with notification progress.
  - `data/`: Repositories, Room Database, and DataStore Preferences.
  - `domain/`: Models and `ToolCatalog`.
  - `feature/`: Feature screens (`home`, `files`, `settings`, `about`, `rotate`, etc.).

## How a Tool Operates End-to-End
1. **Select**: User selects PDF file using Storage Access Framework or Photo Picker.
2. **Cache**: Input file is validated (MIME, %PDF header) and copied to `cacheDir/work/<jobId>/`.
3. **Job**: Hilt WorkManager job executes `PdfTool` engine on IO dispatcher, reporting 0-100% progress.
4. **Save**: Resulting file saved via MediaStore to `Documents/Adeel PDF/`.
5. **Result**: Result screen shows summary, share, open, and next action options.

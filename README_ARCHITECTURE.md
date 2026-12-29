# Arzu Notch — Dynamic Island (POCO X6 Pro 5G / HyperOS)
## Arsitektur: Feature-Based Modular + Colocation + Barrel Files

Package utama: `com.arzunotch.app`

### Prinsip Utama:
1. **Feature-Based / Modular:** Setiap layar/fitur (`island`, `calibrate`, `permissions`) berdiri sendiri di dalam folder `features/`.
2. **Colocation:** UI (`*View.kt` / `*Screen.kt`), State (`*State.kt`), ViewModel (`*ViewModel.kt`), dan komponen spesifik berada di satu folder yang sama.
3. **Barrel Files (`*Export.kt`):** Setiap modul/fitur punya satu pintu ekspor agar *import* dari modul lain tetap bersih dan mudah di-refactor.
4. **Naming Convention:**
   - Screen / Overlay: `[Feature]Screen.kt` / `[Feature]OverlayView.kt`
   - ViewModel: `[Feature]ViewModel.kt`
   - State: `[Feature]State.kt`
   - Hardware/Core Helper: `[Domain]Helper.kt` / `[Domain]Manager.kt`
   - Service: `[Feature]AccessibilityService.kt` / `[Feature]NotificationListener.kt`

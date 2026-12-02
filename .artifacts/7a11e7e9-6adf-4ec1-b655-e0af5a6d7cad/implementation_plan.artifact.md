# Implementation Plan - Floating Window Error Handling & Debug Info Improvement

## Problem Statement
When an error occurs in the floating window (`floating.html`), the error overlay is displayed inside the floating window WebView. Because the floating window display area is narrow (especially when collapsed or compact), copy buttons and error text are cramped and hard/impossible to press.
Furthermore, error output in the floating window often shows line numbers as `?` and lacks stack traces due to missing/undefined error objects or line numbers in certain WebView JavaScript execution contexts.

## User Review Required
> [!IMPORTANT]
> - Floating window errors will now trigger a native system overlay dialog (`WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`) with a scrollable text view, a "Copy Error" button, and a "Close" button, instead of being rendered inside the small floating window WebView.
> - JavaScript error catching (`window.onerror` and `unhandledrejection`) in `app.js` will be enhanced to generate stack traces via `new Error()` and parse line numbers/column numbers from the stack trace if native line numbers are unavailable (`?` or 0), ensuring rich debugging information.

## Proposed Changes

### JavaScript Core (`app.js`)
#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Enhance `window.onerror` and `unhandledrejection` handlers to ensure `stackTrace`, `lineno`, and `colno` are reliably populated using `new Error().stack` parsing when missing.
- Update `showDebugErrorOverlay` to check if `mode === 'floating'` (or if running in floating window context). If so, invoke `Android.showErrorDialog(details)` (if available) instead of appending the DOM overlay inside the floating window WebView.

### Android Service (`FloatingWindowService.kt`)
#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- Add `@JavascriptInterface fun showErrorDialog(errorDetails: String)` in `FloatingWebAppInterface` to display a modal AlertDialog (`TYPE_APPLICATION_OVERLAY`) with a scrollable error message, copy button (with clipboard and Toast), and close button.

## Verification Plan

### Automated Tests
- Build project using `./gradlew assembleDebug` to verify no compilation errors.

### Manual Verification
- Enable Debug Mode in Developer Settings.
- Trigger a test error in the floating window (e.g. calling an undefined function or throwing an error).
- Verify that a separate system overlay dialog appears (not inside the floating window), displaying the full error message, correct line number, column number, and complete stack trace, and that the copy button successfully copies the text to the clipboard.

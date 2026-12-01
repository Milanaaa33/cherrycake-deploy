# North Gates "Hrafnavik" Java Code Formatter

AST-based Java 21 formatter built for the **North Gates / Hrafnavik** style (modeled directly after `AdminController`, `AdminDtos`, and `AdminCatalogService`).

## Signature Rules
1. **Allman Braces:** Opening `{` sits on its own line at the parent indentation for types, methods, multi-statement blocks, `try`/`catch`/`finally`, `switch`, and multi-line lambdas.
2. **Short Single-Return Helpers:** Single-line `{ return expr; }` methods sit on the line directly beneath their signature (`<= 110` chars):
   ```java
   private static String normalizeCode(String code)
   { return code == null ? "" : code.trim().toUpperCase(java.util.Locale.ROOT); }
   ```
3. **Allman Parentheses `(\n    ...\n)`:** Multi-argument records, annotated/long method declarations, and complex/long calls expand `(` and `)` onto their own aligned lines, while short inline calls (`ps.setString(1, value)`, `Map.of("deleted", flag)`) and 1-2 field helper records (`PriceRow(BigDecimal price, boolean inStock) {}`) stay compact on one line.
4. **Braceless Single Statements:** Single-statement `if` / `else` / `for` / `while` bodies omit `{}` with automatic dangling-else protection.
5. **Flush Fluent Chains:** Chained calls (`.stream().filter(...).findFirst().orElseThrow(...)`) align `.method(...)` flush at zero extra indent.
6. **Single-Block Sorted Imports:** Static imports sorted A-Z first, then all regular imports sorted A-Z in one continuous block.

## CLI Usage

```powershell
# Format a single file in place
.\tools\hrafnavik\hrafnavik.cmd path\to\MyClass.java

# Format all Java files in cherrycake-backend
.\tools\hrafnavik\hrafnavik.cmd .\cherrycake-backend\src

# Check formatting in CI (exits 1 if any file differs)
.\tools\hrafnavik\hrafnavik.cmd --check .\cherrycake-backend\src

# Preview line differences without writing
.\tools\hrafnavik\hrafnavik.cmd --diff .\cherrycake-backend\src
```

## VS Code Shortcut
Three tasks are pre-configured in `.vscode/tasks.json`:
- `Hrafnavik: Format Current Java File`
- `Hrafnavik: Format Backend (All Java)`
- `Hrafnavik: Check Backend Formatting`

You can bind `Ctrl+Alt+H` to format the active Java file by adding this to your VS Code `keybindings.json`:
```json
{
  "key": "ctrl+alt+h",
  "command": "workbench.action.tasks.runTask",
  "args": "Hrafnavik: Format Current Java File",
  "when": "editorLangId == java"
}
```

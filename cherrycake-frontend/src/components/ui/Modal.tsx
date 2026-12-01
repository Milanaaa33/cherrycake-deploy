import { useEffect, useId, useRef } from "react";
import { createPortal } from "react-dom";
import type { ReactNode } from "react";

// Generic UI component: no translation hook here (it must render without a Redux Provider).
// Callers pass the translated button text, e.g. closeLabel={t('ui.close', 'Close')}.
type ModalProps = {
  open: boolean;
  title: string;
  children: ReactNode;
  onClose: () => void;
  closeLabel?: string;
};

export default function Modal({ open, title, children, onClose, closeLabel = "Close" }: ModalProps) {
  const titleId = useId();
  const dialogRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;

    const previousFocus = document.activeElement as HTMLElement | null;
    const dialog = dialogRef.current;
    const focusable = () =>
      Array.from(
        dialog?.querySelectorAll<HTMLElement>(
          'button:not([disabled]), input:not([disabled]), select:not([disabled]), a[href], [tabindex]:not([tabindex="-1"])',
        ) ?? [],
      );

    focusable()[0]?.focus();

    // The page behind the dialog must not scroll while it is open.
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        event.preventDefault();
        onClose();
      }

      if (event.key === "Tab") {
        const elements = focusable();
        if (elements.length === 0) {
          event.preventDefault();
          return;
        }

        const first = elements[0];
        const last = elements[elements.length - 1];

        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first.focus();
        }
      }
    }

    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("keydown", handleKeyDown);
      document.body.style.overflow = previousOverflow;
      previousFocus?.focus();
    };
  }, [open, onClose]);

  if (!open) return null;

  // Rendered into <body> through a portal: an ancestor with `transform` / `animation`
  // (e.g. the page transition wrapper) would otherwise turn `position: fixed` into
  // a position relative to that ancestor and the dialog would open far below the viewport.
  return createPortal(
    <div
      className="cc-modal-backdrop"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      style={{
        position: "fixed",
        inset: 0,
        padding: 16,
        background: "rgba(0, 0, 0, 0.55)",
        backdropFilter: "blur(6px)",
        WebkitBackdropFilter: "blur(6px)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        zIndex: 1000,
        overscrollBehavior: "contain",
      }}
    >
      <div
        ref={dialogRef}
        className="cc-modal-panel"
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        style={{
          background: "var(--color-surface)",
          color: "var(--color-text)",
          padding: 20,
          borderRadius: "var(--radius-xl)",
          border: "1.5px solid var(--cherry-border)",
          width: "min(100%, 400px)",
          maxHeight: "min(84vh, 640px)",
          overflowY: "auto",
          boxSizing: "border-box",
          boxShadow: "0 24px 80px rgba(35, 10, 20, 0.25)",
          overscrollBehavior: "contain",
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: 12,
            marginBottom: 12,
          }}
        >
          <h2
            id={titleId}
            style={{
              margin: 0,
              color: "var(--color-text)",
              fontSize: "1.2rem",
              lineHeight: 1.25,
            }}
          >
            {title}
          </h2>
          <button
            type="button"
            className="modal-close-round-btn"
            onClick={onClose}
            aria-label={closeLabel}
            title={closeLabel}
            style={{ flexShrink: 0 }}
          >
            <span aria-hidden="true">&times;</span>
          </button>
        </div>

        {children}
      </div>
    </div>,
    document.body,
  );
}

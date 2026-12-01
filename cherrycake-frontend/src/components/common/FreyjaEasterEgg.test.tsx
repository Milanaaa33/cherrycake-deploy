import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { Provider } from "react-redux";
import { store } from "../../store";
import { FreyjaEasterEgg } from "./FreyjaEasterEgg";

function renderEasterEgg() {
  return render(
    <Provider store={store}>
      <FreyjaEasterEgg />
    </Provider>,
  );
}

function pressKey(key: string, code: string, options: { ctrlKey?: boolean; shiftKey?: boolean } = {}) {
  fireEvent.keyDown(window, {
    key,
    code,
    ctrlKey: options.ctrlKey ?? false,
    shiftKey: options.shiftKey ?? false,
  });
}

afterEach(() => {
  vi.restoreAllMocks();
  cleanup();
});

describe("FreyjaEasterEgg", () => {
  it("does not render the visible floating trigger button", () => {
    const { container } = renderEasterEgg();
    expect(container.querySelector(".cc-freyja-floating-trigger")).toBeNull();
    expect(screen.queryByRole("button")).toBeNull();
  });

  it("opens the 6-box password modal on Ctrl+Shift+I+W+A+L+Y+M while holding Ctrl+Shift", () => {
    const { container } = renderEasterEgg();

    pressKey("I", "KeyI", { ctrlKey: true, shiftKey: true });
    pressKey("W", "KeyW", { ctrlKey: true, shiftKey: true });
    pressKey("A", "KeyA", { ctrlKey: true, shiftKey: true });
    pressKey("L", "KeyL", { ctrlKey: true, shiftKey: true });
    pressKey("Y", "KeyY", { ctrlKey: true, shiftKey: true });
    pressKey("M", "KeyM", { ctrlKey: true, shiftKey: true });

    expect(screen.getByRole("dialog")).toBeTruthy();
    expect(container.querySelectorAll(".cc-freyja-box-input")).toHaveLength(6);
  });

  it("opens the password modal when pressing Ctrl+Shift+I and then typing W A L Y M", () => {
    const { container } = renderEasterEgg();

    pressKey("I", "KeyI", { ctrlKey: true, shiftKey: true });
    pressKey("w", "KeyW");
    pressKey("a", "KeyA");
    pressKey("l", "KeyL");
    pressKey("y", "KeyY");
    pressKey("m", "KeyM");

    expect(screen.getByRole("dialog")).toBeTruthy();
    expect(container.querySelectorAll(".cc-freyja-box-input")).toHaveLength(6);
  });

  it("does not open the modal when typing I W A L Y M without Ctrl+Shift", () => {
    renderEasterEgg();

    pressKey("i", "KeyI");
    pressKey("w", "KeyW");
    pressKey("a", "KeyA");
    pressKey("l", "KeyL");
    pressKey("y", "KeyY");
    pressKey("m", "KeyM");

    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("resets on an unrelated key mid-sequence and opens when restarted cleanly", () => {
    renderEasterEgg();

    pressKey("I", "KeyI", { ctrlKey: true, shiftKey: true });
    pressKey("w", "KeyW");
    pressKey("x", "KeyX");
    pressKey("a", "KeyA");
    pressKey("l", "KeyL");
    pressKey("y", "KeyY");
    pressKey("m", "KeyM");

    expect(screen.queryByRole("dialog")).toBeNull();

    pressKey("I", "KeyI", { ctrlKey: true, shiftKey: true });
    pressKey("w", "KeyW");
    pressKey("a", "KeyA");
    pressKey("l", "KeyL");
    pressKey("y", "KeyY");
    pressKey("m", "KeyM");

    expect(screen.getByRole("dialog")).toBeTruthy();
  });

  it("renders both the epilogue poem and the new poem on the last page (Chapter VII)", () => {
    vi.spyOn(HTMLMediaElement.prototype, "play").mockResolvedValue(undefined);
    vi.spyOn(HTMLMediaElement.prototype, "pause").mockImplementation(() => {});

    const { container } = renderEasterEgg();

    pressKey("I", "KeyI", { ctrlKey: true, shiftKey: true });
    pressKey("W", "KeyW");
    pressKey("A", "KeyA");
    pressKey("L", "KeyL");
    pressKey("Y", "KeyY");
    pressKey("M", "KeyM");

    const inputs = container.querySelectorAll<HTMLInputElement>(".cc-freyja-box-input");
    "FREYJA".split("").forEach((char, idx) => {
      fireEvent.change(inputs[idx], { target: { value: char } });
    });

    expect(container.querySelector(".cc-freyja-overlay")).not.toBeNull();

    pressKey("7", "Digit7");

    const typewriterCard = container.querySelector<HTMLDivElement>(".cc-freyja-typewriter-card");
    expect(typewriterCard).not.toBeNull();
    fireEvent.click(typewriterCard!);

    const poemText = container.querySelector(".cc-freyja-typewriter-text")?.textContent ?? "";
    expect(poemText).toContain("Ни силы страшней, ни прекрасней нет в мире, чем Любовь,");
    expect(poemText).toContain("Пусть сотни столетий легли между нами,");
    expect(poemText).toContain("Друг друга мы встретим в грядущих веках!");
  });
});

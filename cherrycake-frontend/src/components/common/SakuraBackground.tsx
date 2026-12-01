import { useEffect, useRef } from 'react';

interface Petal {
  x: number;
  y: number;
  size: number;
  speedX: number;
  speedY: number;
  rotation: number;
  rotationSpeed: number;
  opacity: number;
}

export function SakuraBackground() {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    if (typeof window === 'undefined') return;
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return;
    if (window.innerWidth < 320) return;

    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const runtime = {
      animationId: 0,
      resizeFrameId: 0,
      paused: typeof document !== 'undefined' ? document.hidden : false,
    };

    const syncCanvasSize = () => {
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
    };
    syncCanvasSize();

    const handleResize = () => {
      if (runtime.resizeFrameId) cancelAnimationFrame(runtime.resizeFrameId);
      runtime.resizeFrameId = requestAnimationFrame(() => {
        runtime.resizeFrameId = 0;
        syncCanvasSize();
      });
    };
    window.addEventListener('resize', handleResize, { passive: true });

    const petalCount = window.innerWidth < 600 ? 10 : window.innerWidth < 1024 ? 18 : 24;
    const petals: Petal[] = [];
    for (let i = 0; i < petalCount; i++) {
      petals.push({
        x: Math.random() * canvas.width,
        y: Math.random() * canvas.height,
        size: Math.random() * 14 + 16,
        speedX: Math.random() * 1.2 - 0.3,
        speedY: Math.random() * 1.0 + 0.6,
        rotation: Math.random() * 360,
        rotationSpeed: Math.random() * 1.8 - 0.9,
        opacity: Math.random() * 0.35 + 0.2,
      });
    }

    const sakuraImg = new Image();
    sakuraImg.src = '/TransparentSakuraFlower.png';

    const drawPetal = (
      x: number,
      y: number,
      size: number,
      rotation: number,
      opacity: number
    ) => {
      if (!sakuraImg.complete || sakuraImg.naturalWidth === 0) return;
      ctx.save();
      ctx.translate(x, y);
      ctx.rotate((rotation * Math.PI) / 180);
      ctx.globalAlpha = opacity;
      ctx.drawImage(sakuraImg, -size / 2, -size / 2, size, size);
      ctx.restore();
    };

    const animate = () => {
      if (runtime.paused) {
        runtime.animationId = 0;
        return;
      }
      const w = canvas.width;
      const h = canvas.height;
      ctx.clearRect(0, 0, w, h);
      petals.forEach((p) => {
        p.x += p.speedX;
        p.y += p.speedY;
        p.rotation += p.rotationSpeed;
        if (p.y > h + 20) {
          p.y = -20;
          p.x = Math.random() * w;
        }
        if (p.x > w + 20) p.x = -20;
        if (p.x < -20) p.x = w + 20;
        drawPetal(p.x, p.y, p.size, p.rotation, p.opacity);
      });
      runtime.animationId = requestAnimationFrame(animate);
    };

    const handleVisibilityChange = () => {
      if (document.hidden) {
        runtime.paused = true;
        if (runtime.animationId) {
          cancelAnimationFrame(runtime.animationId);
          runtime.animationId = 0;
        }
      } else if (runtime.paused) {
        runtime.paused = false;
        runtime.animationId = requestAnimationFrame(animate);
      }
    };

    document.addEventListener('visibilitychange', handleVisibilityChange);
    if (!runtime.paused) {
      runtime.animationId = requestAnimationFrame(animate);
    }

    return () => {
      window.removeEventListener('resize', handleResize);
      document.removeEventListener('visibilitychange', handleVisibilityChange);
      if (runtime.animationId) cancelAnimationFrame(runtime.animationId);
      if (runtime.resizeFrameId) cancelAnimationFrame(runtime.resizeFrameId);
    };
  }, []);

  return (
    <canvas
      ref={canvasRef}
      aria-hidden="true"
      style={{
        position: 'fixed',
        inset: 0,
        width: '100vw',
        height: '100vh',
        pointerEvents: 'none',
        zIndex: 0,
        opacity: 0.85,
      }}
    />
  );
}

export default SakuraBackground;

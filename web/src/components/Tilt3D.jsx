import React, { useRef } from 'react';

/**
 * Wraps children in a div that tilts in 3D under the mouse.
 * Pure CSS variables — no animation libs.
 */
export default function Tilt3D({ children, max = 8, className = '', ...rest }) {
  const ref = useRef(null);

  function onMove(e) {
    const el = ref.current;
    if (!el) return;
    const r = el.getBoundingClientRect();
    const px = (e.clientX - r.left) / r.width;
    const py = (e.clientY - r.top) / r.height;
    const ry = (px - 0.5) * (max * 2);
    const rx = (0.5 - py) * (max * 2);
    el.style.setProperty('--rx', `${rx}deg`);
    el.style.setProperty('--ry', `${ry}deg`);
    el.style.setProperty('--mx', `${px * 100}%`);
    el.style.setProperty('--my', `${py * 100}%`);
  }

  function onLeave() {
    const el = ref.current;
    if (!el) return;
    el.style.setProperty('--rx', `0deg`);
    el.style.setProperty('--ry', `0deg`);
  }

  return (
    <div
      ref={ref}
      onMouseMove={onMove}
      onMouseLeave={onLeave}
      className={`tilt3d ${className}`}
      {...rest}
    >
      <div className="tilt3d-inner">{children}</div>
      <div className="tilt3d-shine" aria-hidden="true" />
    </div>
  );
}

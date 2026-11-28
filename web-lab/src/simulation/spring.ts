import { useEffect, useRef, useState } from "react";

export interface SpringState {
  x: number;
  v: number;
  t: number;
}

export function useSpringSimulation() {
  const [mass, setMass] = useState(0.4);
  const [x, setX] = useState(0);
  const [velocity, setVelocity] = useState(0);
  const [running, setRunning] = useState(false);
  const [showForces, setShowForces] = useState(true);
  const state = useRef<SpringState>({ x: 0, v: 0, t: 0 });
  useEffect(() => {
    if (!running) return;
    let frame = 0;
    let last = performance.now();
    const tick = (now: number) => {
      const next = stepSpring(state.current, (now - last) / 1000, 19.6, mass, 0.85);
      last = now;
      state.current = next;
      setX(next.x);
      setVelocity(next.v);
      frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [running, mass]);
  const move = (value: number) => { state.current = { ...state.current, x: value, v: 0 }; setX(value); setVelocity(0); };
  return { mass, setMass, x, setX: move, velocity, running, setRunning, showForces, setShowForces, springConstant: 19.6 };
}

export interface SpringReadings extends SpringState {
  acceleration: number;
  springForce: number;
  frictionForce: number;
}

export function stepSpring(
  state: SpringState,
  dt: number,
  k: number,
  mass: number,
  damping: number,
): SpringState {
  const safeDt = Math.max(0, Math.min(dt, 0.04));
  const acceleration = (-k * state.x - damping * state.v) / Math.max(mass, 0.05);
  const velocity = state.v + acceleration * safeDt;
  return {
    x: Math.max(-0.22, Math.min(0.22, state.x + velocity * safeDt)),
    v: velocity,
    t: state.t + safeDt,
  };
}

export function readSpring(
  state: SpringState,
  k: number,
  mass: number,
  damping: number,
): SpringReadings {
  const springForce = -k * state.x;
  const frictionForce = -damping * state.v;
  return {
    ...state,
    springForce,
    frictionForce,
    acceleration: (springForce + frictionForce) / Math.max(mass, 0.05),
  };
}

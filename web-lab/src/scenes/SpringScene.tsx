import { useMemo } from "react";
import { Canvas } from "@react-three/fiber";
import { OrbitControls } from "@react-three/drei";
import * as THREE from "three";

interface Props {
  x: number;
  velocity: number;
  showForces: boolean;
  onDrag: (x: number) => void;
}

function Coil({ endX }: { endX: number }) {
  const geometry = useMemo(() => {
    const startX = -3.65;
    const length = Math.max(0.9, endX - startX);
    const turns = 13;
    const points: THREE.Vector3[] = [];
    for (let i = 0; i <= turns * 14; i += 1) {
      const t = i / (turns * 14);
      const angle = t * turns * Math.PI * 2;
      points.push(new THREE.Vector3(
        startX + length * t,
        0.1 + Math.sin(angle) * 0.23,
        Math.cos(angle) * 0.23,
      ));
    }
    return new THREE.TubeGeometry(new THREE.CatmullRomCurve3(points), 220, 0.045, 9, false);
  }, [endX]);

  return (
    <mesh geometry={geometry} castShadow>
      <meshStandardMaterial color="#aab4bf" metalness={0.86} roughness={0.24} />
    </mesh>
  );
}

function ForceArrow({ x, color, direction }: { x: number; color: string; direction: number }) {
  const length = Math.max(0.18, Math.min(1.1, Math.abs(direction) * 0.075));
  const sign = direction >= 0 ? 1 : -1;
  return (
    <group position={[x, 0.82, 0.45]}>
      <mesh position={[sign * length * 0.5, 0, 0]}>
        <cylinderGeometry args={[0.025, 0.025, length, 8]} />
        <meshBasicMaterial color={color} />
      </mesh>
      <mesh position={[sign * length, 0, 0]} rotation={[0, 0, sign > 0 ? -Math.PI / 2 : Math.PI / 2]}>
        <coneGeometry args={[0.085, 0.18, 12]} />
        <meshBasicMaterial color={color} />
      </mesh>
    </group>
  );
}

export function SpringScene({ x, velocity, showForces, onDrag }: Props) {
  const massX = 1.45 + x * 6;
  return (
    <Canvas
      camera={{ position: [0, 2.4, 8.6], fov: 42 }}
      dpr={[1, 1.5]}
      gl={{ antialias: true, powerPreference: "low-power" }}
      fallback={<div className="render-fallback">3D preview is unavailable on this device. Use the controls to continue the simulation.</div>}
      shadows
    >
      <color attach="background" args={["#14191e"]} />
      <ambientLight intensity={0.7} />
      <directionalLight position={[1, 6, 5]} intensity={2.1} castShadow />
      <pointLight position={[-3, 2, 1]} intensity={22} color="#2f91ff" />
      <mesh position={[0, -0.78, 0]} rotation={[-Math.PI / 2, 0, 0]} receiveShadow>
        <planeGeometry args={[14, 8]} />
        <meshStandardMaterial color="#20262d" roughness={0.64} metalness={0.25} />
      </mesh>
      <gridHelper args={[14, 28, "#35404a", "#293139"]} position={[0, -0.76, 0]} />
      <mesh position={[-4.35, 0, 0]} castShadow>
        <boxGeometry args={[0.42, 2.4, 1.2]} />
        <meshStandardMaterial color="#67717c" metalness={0.72} roughness={0.3} />
      </mesh>
      <mesh position={[-4.05, 0.08, 0]} castShadow>
        <cylinderGeometry args={[0.26, 0.26, 0.5, 32]} />
        <meshStandardMaterial color="#aeb7c0" metalness={0.9} roughness={0.2} />
      </mesh>
      <Coil endX={massX - 0.58} />
      <mesh
        position={[massX, 0, 0]}
        castShadow
        onPointerDown={(event) => {
          event.stopPropagation();
          event.target.setPointerCapture(event.pointerId);
          onDrag(Math.max(-0.2, Math.min(0.2, (event.point.x - 1.45) / 6)));
        }}
        onPointerMove={(event) => {
          if ((event.buttons & 1) === 1) {
            event.stopPropagation();
            onDrag(Math.max(-0.2, Math.min(0.2, (event.point.x - 1.45) / 6)));
          }
        }}
      >
        <boxGeometry args={[1.35, 1.05, 1.15]} />
        <meshStandardMaterial color="#176ce0" metalness={0.45} roughness={0.28} />
      </mesh>
      {showForces && (
        <>
          <ForceArrow x={massX} color="#9bdc6f" direction={-x * 20} />
          <ForceArrow x={massX} color="#f26d59" direction={-velocity * 3} />
        </>
      )}
      <OrbitControls enablePan={false} minDistance={6} maxDistance={12} maxPolarAngle={Math.PI / 2} />
    </Canvas>
  );
}

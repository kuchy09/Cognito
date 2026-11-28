import { useMemo } from "react";
import { Canvas } from "@react-three/fiber";
import { OrbitControls } from "@react-three/drei";
import * as THREE from "three";

export type MoleculeSample = "Capsid" | "DNA helix" | "Silicate lattice";

interface AtomData {
  position: [number, number, number];
  color: string;
  radius: number;
}

function buildModel(sample: MoleculeSample): { atoms: AtomData[]; bonds: [number, number][] } {
  const atoms: AtomData[] = [];
  const bonds: [number, number][] = [];
  if (sample === "DNA helix") {
    const count = 38;
    for (let i = 0; i < count; i += 1) {
      const angle = i * 0.52;
      const y = (i - count / 2) * 0.105;
      const first = atoms.length;
      atoms.push({ position: [Math.cos(angle) * 0.78, y, Math.sin(angle) * 0.78], color: "#48c6da", radius: 0.095 });
      atoms.push({ position: [Math.cos(angle + Math.PI) * 0.78, y, Math.sin(angle + Math.PI) * 0.78], color: "#e7aa64", radius: 0.095 });
      if (i > 0) {
        bonds.push([first - 2, first]);
        bonds.push([first - 1, first + 1]);
      }
      bonds.push([first, first + 1]);
    }
    return { atoms, bonds };
  }
  if (sample === "Silicate lattice") {
    const side = 5;
    for (let x = 0; x < side; x += 1) {
      for (let y = 0; y < side; y += 1) {
        for (let z = 0; z < side; z += 1) {
          const index = atoms.length;
          atoms.push({
            position: [(x - 2) * 0.48, (y - 2) * 0.48, (z - 2) * 0.48],
            color: (x + y + z) % 2 === 0 ? "#88d6e2" : "#e7ad6b",
            radius: (x + y + z) % 2 === 0 ? 0.115 : 0.075,
          });
          if (x > 0) bonds.push([index - side * side, index]);
          if (y > 0) bonds.push([index - side, index]);
          if (z > 0) bonds.push([index - 1, index]);
        }
      }
    }
    return { atoms, bonds };
  }
  const count = 92;
  const golden = Math.PI * (3 - Math.sqrt(5));
  for (let i = 0; i < count; i += 1) {
    const y = 1 - (i / (count - 1)) * 2;
    const radius = Math.sqrt(1 - y * y);
    const theta = golden * i;
    const position: [number, number, number] = [
      Math.cos(theta) * radius * 1.7,
      y * 1.7,
      Math.sin(theta) * radius * 1.7,
    ];
    atoms.push({ position, color: i % 5 === 0 ? "#e9a95f" : "#56bad7", radius: i % 5 === 0 ? 0.12 : 0.085 });
    if (i > 0) bonds.push([i - 1, i]);
    if (i > 8 && i % 3 === 0) bonds.push([i - 8, i]);
  }
  return { atoms, bonds };
}

function Bond({ start, end }: { start: [number, number, number]; end: [number, number, number] }) {
  const { position, quaternion, length } = useMemo(() => {
    const from = new THREE.Vector3(...start);
    const to = new THREE.Vector3(...end);
    const direction = to.clone().sub(from);
    const midpoint = from.clone().add(to).multiplyScalar(0.5);
    return {
      position: midpoint.toArray() as [number, number, number],
      quaternion: new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), direction.clone().normalize()),
      length: direction.length(),
    };
  }, [start, end]);
  return (
    <mesh position={position} quaternion={quaternion}>
      <cylinderGeometry args={[0.018, 0.018, length, 6]} />
      <meshStandardMaterial color="#738b96" metalness={0.5} roughness={0.45} />
    </mesh>
  );
}

function Model({ sample, zoom, focus, illumination }: { sample: MoleculeSample; zoom: number; focus: number; illumination: string }) {
  const { atoms, bonds } = useMemo(() => buildModel(sample), [sample]);
  const lightColor = illumination === "Dark field" ? "#299ab6" : illumination === "Cross-polarized" ? "#a8d7e2" : "#ffffff";
  return (
    <group scale={zoom}>
      <pointLight position={[0, 1.5, 3.8]} intensity={2.4 * (0.4 + focus / 100)} color={lightColor} />
      {bonds.map(([a, b], i) => (
        <Bond key={"bond-" + i} start={atoms[a].position} end={atoms[b].position} />
      ))}
      {atoms.map((atom, i) => (
        <mesh key={"atom-" + i} position={atom.position} scale={Math.max(0.65, focus / 100)}>
          <sphereGeometry args={[atom.radius, 12, 10]} />
          <meshStandardMaterial color={atom.color} roughness={0.32} metalness={0.16} emissive={illumination === "Dark field" ? atom.color : "#000000"} emissiveIntensity={illumination === "Dark field" ? 0.18 : 0} />
        </mesh>
      ))}
    </group>
  );
}

export function MoleculeScene({ sample, magnification, focus, illumination }: { sample: MoleculeSample; magnification: number; focus: number; illumination: string }) {
  const zoom = magnification / 40;
  return (
    <Canvas
      camera={{ position: [0, 0, 7.2], fov: 42 }}
      dpr={[1, 1.5]}
      gl={{ antialias: true, powerPreference: "low-power" }}
      fallback={<div className="render-fallback">3D preview is unavailable on this device.</div>}
    >
      <color attach="background" args={["#101b24"]} />
      <ambientLight intensity={0.7} />
      <directionalLight position={[4, 5, 6]} intensity={2.1} />
      <Model sample={sample} zoom={zoom} focus={focus} illumination={illumination} />
      <OrbitControls enablePan={false} autoRotate autoRotateSpeed={0.42} minDistance={4} maxDistance={12} />
    </Canvas>
  );
}

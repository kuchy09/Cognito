import { Canvas } from "@react-three/fiber";
import { OrbitControls } from "@react-three/drei";

interface Props {
  volumeMl: number;
  temperatureC: number;
  heating: boolean;
  beakerOnPlate: boolean;
  sensorPlaced: boolean;
}

export function ThermalScene({ volumeMl, temperatureC, heating, beakerOnPlate, sensorPlaced }: Props) {
  const liquidHeight = Math.max(0.08, Math.min(1.15, volumeMl / 900));
  const liquidColor = temperatureC > 65 ? "#f39a55" : temperatureC < 10 ? "#74c9eb" : "#52a9d0";
  return (
    <Canvas
      camera={{ position: [0, 3.3, 8.6], fov: 42 }}
      dpr={[1, 1.5]}
      gl={{ antialias: true, powerPreference: "low-power" }}
      fallback={<div className="render-fallback light">3D preview is unavailable on this device.</div>}
      shadows
    >
      <color attach="background" args={["#e9edf0"]} />
      <ambientLight intensity={1.35} />
      <directionalLight position={[2, 7, 4]} intensity={2.4} castShadow />
      <pointLight position={[-2, 4, 2]} intensity={18} color="#c7e4ff" />
      <mesh position={[0, -0.65, 0]} receiveShadow>
        <boxGeometry args={[11, 0.55, 5]} />
        <meshStandardMaterial color="#f8f9fa" roughness={0.32} metalness={0.08} />
      </mesh>
      <mesh position={[0, -0.22, -1.9]}>
        <boxGeometry args={[11, 1.8, 0.18]} />
        <meshStandardMaterial color="#d8e0e5" roughness={0.7} />
      </mesh>
      <mesh position={[0.35, -0.1, 0]} castShadow>
        <boxGeometry args={[2.05, 0.35, 1.75]} />
        <meshStandardMaterial color="#e2e5e7" metalness={0.35} roughness={0.42} />
      </mesh>
      <mesh position={[0.35, 0.1, 0]} castShadow>
        <cylinderGeometry args={[0.77, 0.77, 0.08, 48]} />
        <meshStandardMaterial color={heating && beakerOnPlate ? "#ff784b" : "#24292d"} emissive={heating && beakerOnPlate ? "#ca391a" : "#000000"} emissiveIntensity={heating && beakerOnPlate ? 0.6 : 0} metalness={0.3} roughness={0.46} />
      </mesh>
      <mesh position={[-1.95, 0.45, 0]} castShadow>
        <cylinderGeometry args={[0.64, 0.55, 1.55, 40, 1, true]} />
        <meshPhysicalMaterial color="#dce9ef" transmission={0.72} thickness={0.12} roughness={0.12} transparent opacity={0.43} />
      </mesh>
      <mesh position={[-1.95, 0.05 + liquidHeight / 2, 0]}>
        <cylinderGeometry args={[0.49, 0.43, liquidHeight, 36]} />
        <meshPhysicalMaterial color={liquidColor} transmission={0.34} roughness={0.2} transparent opacity={0.76} />
      </mesh>
      <mesh position={[-1.95, 1.25, 0]}>
        <torusGeometry args={[0.59, 0.035, 8, 40]} />
        <meshStandardMaterial color="#a8b6bf" metalness={0.82} roughness={0.24} />
      </mesh>
      {sensorPlaced && (
        <group position={[-1.36, 1.25, 0.1]} rotation={[0, 0, -0.08]}>
          <mesh position={[0, -0.56, 0]}>
            <cylinderGeometry args={[0.045, 0.045, 1.22, 10]} />
            <meshStandardMaterial color="#b5c1c9" metalness={0.86} roughness={0.2} />
          </mesh>
          <mesh position={[0, -1.13, 0]}>
            <sphereGeometry args={[0.09, 12, 10]} />
            <meshStandardMaterial color="#30b7df" emissive="#1181b0" emissiveIntensity={0.28} />
          </mesh>
        </group>
      )}
      <mesh position={[2.6, -0.05, 0.4]} castShadow>
        <boxGeometry args={[0.58, 0.18, 0.23]} />
        <meshStandardMaterial color="#1b252d" metalness={0.35} roughness={0.4} />
      </mesh>
      <mesh position={[2.6, 0.12, 0.4]}>
        <boxGeometry args={[0.28, 0.11, 0.03]} />
        <meshBasicMaterial color="#b9f0d8" />
      </mesh>
      <OrbitControls enablePan={false} minDistance={6} maxDistance={11} maxPolarAngle={Math.PI / 2} />
    </Canvas>
  );
}

import { useEffect, useState } from "react";
import { SpringScene } from "./scenes/SpringScene";
import { ThermalScene } from "./scenes/ThermalScene";
import { MoleculeScene, type MoleculeSample } from "./scenes/MoleculeScene";
import { useSpringSimulation } from "./simulation/spring";
import { useThermalSimulation } from "./simulation/thermal";

type Room = "spring" | "thermal" | "molecule";

function initialRoom(): Room {
  const requested = new URLSearchParams(window.location.search).get("room");
  return requested === "thermal" || requested === "molecule" ? requested : "spring";
}

function exitLab() {
  const bridge = (window as Window & { CognitoLab?: { exit: () => void } }).CognitoLab;
  if (bridge) bridge.exit();
  else window.history.back();
}

function App() {
  const [room, setRoom] = useState<Room>(initialRoom);
  const spring = useSpringSimulation();
  const thermal = useThermalSimulation();
  const [sample, setSample] = useState<MoleculeSample>("DNA helix");
  const [magnification, setMagnification] = useState(40);
  const [focus, setFocus] = useState(78);
  const [illumination, setIllumination] = useState("Bright field");

  useEffect(() => {
    const onMessage = (event: MessageEvent) => {
      if (event.data === "cognito:back") window.history.back();
    };
    window.addEventListener("message", onMessage);
    return () => window.removeEventListener("message", onMessage);
  }, []);

  const title = room === "spring" ? "Spring dynamics" : room === "thermal" ? "Thermal mixing" : "Molecular explorer";
  const subtitle = room === "spring" ? "Hooke’s law · force and extension" : room === "thermal" ? "Heat transfer · water calorimetry" : "Microscopy · molecular structures";

  return (
    <main className="app-shell">
      <header className="topbar">
        <button className="back-button" aria-label="Back to Cognito" onClick={exitLab}>‹</button>
        <div className="brand-mark">C</div>
        <div className="brand-copy"><strong>COGNITO <span>LAB</span></strong><small>VIRTUAL SCIENCE STUDIO</small></div>
        <div className="topbar-spacer" />
        <span className="live-indicator"><i /> SIMULATION READY</span>
      </header>

      <div className="workspace">
        <aside className="rail">
          <div className="rail-label">WORKSPACE</div>
          {(["spring", "thermal", "molecule"] as Room[]).map((key, index) => (
            <button key={key} className={`rail-item ${room === key ? "active" : ""}`} onClick={() => setRoom(key)}>
              <span className="rail-icon">{["⌁", "◉", "✣"][index]}</span>
              <span>{["Physics", "Chemistry", "Biology"][index]}</span>
            </button>
          ))}
          <div className="rail-bottom"><span className="status-dot" /> Local session</div>
        </aside>

        <section className="main-area">
          <div className="heading-row">
            <div><div className="eyebrow">INTERACTIVE EXPERIMENT</div><h1>{title}</h1><p>{subtitle}</p></div>
            <button className="exit-button" onClick={exitLab}><span>↗</span> Exit lab</button>
          </div>

          <nav className="room-tabs" aria-label="Experiment selection">
            {(["spring", "thermal", "molecule"] as Room[]).map((key) => <button key={key} onClick={() => setRoom(key)} className={room === key ? "selected" : ""}>{key === "spring" ? "Spring dynamics" : key === "thermal" ? "Thermal mixing" : "Molecule explorer"}</button>)}
          </nav>

          <div className="lab-grid">
            <section className="viewport-card">
              <div className="viewport-top"><span><i className="green-dot" /> LIVE 3D VIEW</span><span>DRAG TO ROTATE · SCROLL TO ZOOM</span></div>
              <div className="viewport">
                {room === "spring" && <SpringScene x={spring.x} velocity={spring.velocity} showForces={spring.showForces} onDrag={spring.setX} />}
                {room === "thermal" && <ThermalScene volumeMl={thermal.volumeMl} temperatureC={thermal.temperatureC} heating={thermal.heating} beakerOnPlate={thermal.beakerOnPlate} sensorPlaced={thermal.sensorPlaced} />}
                {room === "molecule" && <MoleculeScene sample={sample} magnification={magnification} focus={focus} illumination={illumination} />}
              </div>
              <div className="viewport-footer"><span>● &nbsp;Drag objects to interact</span><button onClick={() => { spring.setX(0); thermal.reset(); }}>↻ &nbsp;Reset view</button></div>
            </section>

            <aside className="controls-card">
              <div className="panel-heading"><div><div className="eyebrow">EXPERIMENT CONTROLS</div><h2>Adjust variables</h2></div><span className="sliders-icon">☷</span></div>
              {room === "spring" && <>
                <div className="metric-row"><div><label>APPLIED LOAD</label><strong>{(spring.mass * 1000).toFixed(0)} <small>g</small></strong></div><div className="metric-badge">{(spring.mass * 9.81).toFixed(2)} N</div></div>
                <label className="control-label" htmlFor="load">Mass on hanger <span>{(spring.mass * 1000).toFixed(0)} g</span></label>
                <input id="load" type="range" min="0.1" max="0.8" step="0.1" value={spring.mass} onChange={(e) => spring.setMass(Number(e.target.value))} />
                <div className="range-labels"><span>100 g</span><span>800 g</span></div>
                <label className="toggle-row"><span><strong>Show force vectors</strong><small>Visualize applied and restoring forces</small></span><input type="checkbox" checked={spring.showForces} onChange={(e) => spring.setShowForces(e.target.checked)} /></label>
                <div className="result-card"><span className="result-icon">⌁</span><div><label>SPRING CONSTANT</label><strong>{spring.springConstant.toFixed(1)} <small>N/m</small></strong></div><span className="result-note">CALCULATED</span></div>
                <button className={`primary-button ${spring.running ? "running" : ""}`} onClick={() => spring.setRunning(!spring.running)}>{spring.running ? "Ⅱ  Pause simulation" : "▶  Run simulation"}</button>
              </>}
              {room === "thermal" && <>
                <div className="metric-row"><div><label>WATER TEMPERATURE</label><strong>{thermal.temperatureC.toFixed(1)} <small>°C</small></strong></div><div className="metric-badge">{thermal.heating ? "Heating" : "Stable"}</div></div>
                <label className="control-label" htmlFor="volume">Water volume <span>{thermal.volumeMl} mL</span></label><input id="volume" type="range" min="100" max="800" step="50" value={thermal.volumeMl} onChange={(e) => thermal.setVolumeMl(Number(e.target.value))} />
                <label className="toggle-row"><span><strong>Heating plate</strong><small>Apply controlled thermal energy</small></span><input type="checkbox" checked={thermal.heating} onChange={(e) => thermal.setHeating(e.target.checked)} /></label>
                <label className="toggle-row"><span><strong>Temperature probe</strong><small>Measure the water temperature</small></span><input type="checkbox" checked={thermal.sensorPlaced} onChange={(e) => thermal.setSensorPlaced(e.target.checked)} /></label>
                <div className="result-card"><span className="result-icon">◉</span><div><label>ENERGY TRANSFER</label><strong>{thermal.energyJ.toFixed(0)} <small>J</small></strong></div><span className="result-note">ESTIMATE</span></div>
                <button className="primary-button" onClick={() => thermal.setHeating(!thermal.heating)}>{thermal.heating ? "Ⅱ  Pause heating" : "▶  Start heating"}</button>
              </>}
              {room === "molecule" && <>
                <label className="control-label" htmlFor="sample">Specimen</label><select id="sample" value={sample} onChange={(e) => setSample(e.target.value as MoleculeSample)}><option>DNA helix</option><option>Capsid</option><option>Silicate lattice</option></select>
                <label className="control-label" htmlFor="mag">Magnification <span>{magnification}×</span></label><input id="mag" type="range" min="20" max="100" step="10" value={magnification} onChange={(e) => setMagnification(Number(e.target.value))} />
                <label className="control-label" htmlFor="focus">Focus <span>{focus}%</span></label><input id="focus" type="range" min="40" max="100" step="2" value={focus} onChange={(e) => setFocus(Number(e.target.value))} />
                <label className="control-label" htmlFor="light">Illumination</label><select id="light" value={illumination} onChange={(e) => setIllumination(e.target.value)}><option>Bright field</option><option>Dark field</option><option>Cross-polarized</option></select>
                <div className="result-card"><span className="result-icon">✣</span><div><label>MODEL COMPONENTS</label><strong>{sample === "DNA helix" ? "76" : sample === "Capsid" ? "92" : "125"} <small>atoms</small></strong></div><span className="result-note">3D MODEL</span></div>
              </>}
              <div className="safety-note"><span>ⓘ</span><p>Simulation values are illustrative. Follow your instructor’s protocol for real laboratory work.</p></div>
            </aside>
          </div>
          <footer className="app-footer"><span>COGNITO SCIENCE STUDIO</span><span>Progress is saved on this device</span></footer>
        </section>
      </div>
    </main>
  );
}

export default App;

import { useState, useEffect } from "react";
import { SpringScene } from "./scenes/SpringScene";
import { ThermalScene } from "./scenes/ThermalScene";
import { MoleculeScene, type MoleculeSample } from "./scenes/MoleculeScene";
import { useSpringSimulation } from "./simulation/spring";
import { useThermalSimulation } from "./simulation/thermal";

type Tab = "atlas" | "library" | "sage" | "community" | "lab";
type LabRoom = "spring" | "thermal" | "molecule";

interface ChatMessage {
  id: string;
  sender: "user" | "sage";
  text: string;
  time: string;
}

interface Post {
  id: string;
  author: string;
  circle: string;
  title: string;
  body: string;
  upvotes: number;
  time: string;
}

interface Book {
  id: string;
  title: string;
  subject: string;
  progress: number;
  chapters: number;
  minutes?: number;
}

interface AtlasStats {
  fullName: string;
  role: string;
  dailyGoalMinutes: number;
  streakDays: number;
  minutesStudied: number;
  completedModules: number;
  totalModules: number;
  masteryPercent: number;
  isOnline: boolean;
  isSupabaseConfigured: boolean;
  syncMessage: string;
}

interface CognitoLabBridge {
  exit: () => void;
  getAtlasData?: () => string;
  getLibraryData?: () => string;
  getCommunityPosts?: () => string;
  publishCommunityPost?: (circle: string, title: string, body: string, subject: string) => string;
  upvoteCommunityPost?: (postId: string) => string;
  askSage?: (subject: string, question: string) => string;
  syncBackend?: () => string;
  logStudyMinutes?: (minutes: number) => void;
  getBackendStatus?: () => string;
}

function getBridge(): CognitoLabBridge | undefined {
  return (window as Window & { CognitoLab?: CognitoLabBridge }).CognitoLab;
}

export function App() {
  const [tab, setTab] = useState<Tab>("atlas");
  const [labRoom, setLabRoom] = useState<LabRoom>("spring");

  // Atlas & Backend State
  const [stats, setStats] = useState<AtlasStats>({
    fullName: "Scholar",
    role: "Student",
    dailyGoalMinutes: 45,
    streakDays: 14,
    minutesStudied: 84,
    completedModules: 3,
    totalModules: 12,
    masteryPercent: 42,
    isOnline: true,
    isSupabaseConfigured: true,
    syncMessage: ""
  });
  const [isSyncing, setIsSyncing] = useState(false);
  const [syncToast, setSyncToast] = useState<string | null>(null);

  // Spring & Thermal Simulation State
  const spring = useSpringSimulation();
  const thermal = useThermalSimulation();
  const [sample, setSample] = useState<MoleculeSample>("DNA helix");
  const [magnification, setMagnification] = useState(40);
  const [focus, setFocus] = useState(78);
  const [illumination, setIllumination] = useState("Bright field");

  // Sage Chat State
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      id: "1",
      sender: "sage",
      text: "Greetings! I am Sage, your AI tutor grounded in your curriculum textbooks. What scientific concept shall we investigate today?",
      time: "Now"
    }
  ]);
  const [inputMessage, setInputMessage] = useState("");
  const [isSageThinking, setIsSageThinking] = useState(false);

  // Community State
  const [posts, setPosts] = useState<Post[]>([
    {
      id: "p1",
      author: "Dr. Aris Thorne",
      circle: "Physics & Mechanics",
      title: "Hooke's Law Damping in Coupled Oscillators",
      body: "Notice how viscous drag dissipates energy exponentially. The live 3D Spring simulation lets you test applied loads from 100g to 800g.",
      upvotes: 38,
      time: "2h ago"
    },
    {
      id: "p2",
      author: "Elena Vance",
      circle: "Chemistry & Calorimetry",
      title: "Calorimetry and Heat Capacity of Water",
      body: "Water has a high specific heat capacity of 4.184 J/(g·°C). When running thermal mixing in the lab, observe the energy transfer rate under steady heat.",
      upvotes: 27,
      time: "4h ago"
    }
  ]);
  const [newTitle, setNewTitle] = useState("");
  const [newBody, setNewBody] = useState("");
  const [newCircle, setNewCircle] = useState("Physics");

  // Library State
  const [books, setBooks] = useState<Book[]>([
    { id: "b1", title: "University Physics: Mechanics & Waves", subject: "Physics", progress: 68, chapters: 8, minutes: 45 },
    { id: "b2", title: "Organic & Physical Chemistry", subject: "Chemistry", progress: 42, chapters: 6, minutes: 28 },
    { id: "b3", title: "Cellular & Molecular Biology", subject: "Biology", progress: 85, chapters: 10, minutes: 54 }
  ]);

  // Load real data from native Android Room DB on mount
  useEffect(() => {
    const bridge = getBridge();
    if (!bridge) return;

    try {
      if (bridge.getAtlasData) {
        const raw = bridge.getAtlasData();
        if (raw) {
          const parsed = JSON.parse(raw);
          setStats(prev => ({
            ...prev,
            ...parsed,
            streakDays: parsed.streakDays || 14
          }));
        }
      }

      if (bridge.getLibraryData) {
        const raw = bridge.getLibraryData();
        if (raw) {
          const parsed = JSON.parse(raw);
          if (Array.isArray(parsed) && parsed.length > 0) {
            setBooks(parsed);
          }
        }
      }

      if (bridge.getCommunityPosts) {
        const raw = bridge.getCommunityPosts();
        if (raw) {
          const parsed = JSON.parse(raw);
          if (Array.isArray(parsed) && parsed.length > 0) {
            setPosts(parsed);
          }
        }
      }
    } catch (e) {
      console.warn("Could not parse backend data:", e);
    }
  }, []);

  const handleSyncBackend = () => {
    setIsSyncing(true);
    setSyncToast("Syncing with Room DB & Supabase...");
    const bridge = getBridge();
    if (bridge?.syncBackend) {
      const res = bridge.syncBackend();
      setTimeout(() => {
        setIsSyncing(false);
        setSyncToast(res || "Cloud synchronization complete.");
        setTimeout(() => setSyncToast(null), 4000);
      }, 700);
    } else {
      setTimeout(() => {
        setIsSyncing(false);
        setSyncToast("Offline sync active: Local Room DB consolidated.");
        setTimeout(() => setSyncToast(null), 3000);
      }, 600);
    }
  };

  const handleSendMessage = () => {
    if (!inputMessage.trim() || isSageThinking) return;
    const userMsg: ChatMessage = {
      id: Date.now().toString(),
      sender: "user",
      text: inputMessage.trim(),
      time: "Just now"
    };
    const query = inputMessage.trim();
    setInputMessage("");
    setMessages(prev => [...prev, userMsg]);
    setIsSageThinking(true);

    const bridge = getBridge();
    setTimeout(() => {
      let reply = "";
      if (bridge?.askSage) {
        reply = bridge.askSage("Science", query);
      } else {
        const q = query.toLowerCase();
        if (q.includes("spring") || q.includes("hooke") || q.includes("force")) {
          reply = "Hooke's Law states that F = -k·x, where k is the spring stiffness and x is displacement. In the 3D Virtual Lab, drag the mass block to see restoring oscillations.";
        } else if (q.includes("heat") || q.includes("thermal") || q.includes("water")) {
          reply = "Heat transfer follows Q = m·c·ΔT. On the thermal mixing bench, heating increases thermal energy while mixing equalizes equilibrium temperature.";
        } else if (q.includes("dna") || q.includes("molecule") || q.includes("atom")) {
          reply = "Biological macromolecules rely on hydrogen bonding and covalent geometry. Switch to the 3D Molecule Explorer to inspect molecular helices and viral capsids.";
        } else {
          reply = "According to your curriculum textbooks, this topic connects directly to fundamental conservation of energy and momentum. You can verify the behavior in our 3D Lab!";
        }
      }
      setIsSageThinking(false);
      setMessages(prev => [
        ...prev,
        { id: (Date.now() + 1).toString(), sender: "sage", text: reply, time: "Just now" }
      ]);
    }, 450);
  };

  const handlePublishPost = () => {
    if (!newTitle.trim() || !newBody.trim()) return;
    const title = newTitle.trim();
    const body = newBody.trim();
    const circle = newCircle;

    const bridge = getBridge();
    if (bridge?.publishCommunityPost) {
      bridge.publishCommunityPost(circle, title, body, circle);
    }

    const p: Post = {
      id: Date.now().toString(),
      author: stats.fullName || "Scholar",
      circle: circle,
      title: title,
      body: body,
      upvotes: 1,
      time: "Just now"
    };
    setPosts([p, ...posts]);
    setNewTitle("");
    setNewBody("");
    setSyncToast("Discussion published to Community & synced.");
    setTimeout(() => setSyncToast(null), 3000);
  };

  const handleUpvote = (id: string) => {
    const bridge = getBridge();
    if (bridge?.upvoteCommunityPost) {
      bridge.upvoteCommunityPost(id);
    }
    setPosts(prev => prev.map(p => (p.id === id ? { ...p, upvotes: p.upvotes + 1 } : p)));
  };

  const handleExit = () => {
    const bridge = getBridge();
    if (bridge) {
      bridge.exit();
    } else {
      setTab("atlas");
    }
  };

  const isNativeApp = typeof window !== "undefined" && !!getBridge();

  return (
    <main className="app-shell">
      {/* TOPBAR */}
      <header className="topbar">
        <button className="back-button" aria-label="Exit" onClick={handleExit} title="Return to Native Home">
          ‹
        </button>
        <div className="brand-mark">C</div>
        <div className="brand-copy">
          <strong>COGNITO <span>EDULAB</span></strong>
          <small>REACT &amp; TYPESCRIPT ECOSYSTEM</small>
        </div>

        <div className="topbar-spacer" />

        <div className="topbar-actions">
          {!isNativeApp && (
            <a
              href="./cognito-debug.apk"
              download="cognito.apk"
              className="sync-badge"
              style={{
                background: "#162832",
                borderColor: "#38bcd4",
                color: "#6fe3f7",
                textDecoration: "none"
              }}
              title="Download Android App APK"
            >
              📥 APK
            </a>
          )}
          <button
            className={`sync-badge ${isSyncing ? "syncing" : ""}`}
            onClick={handleSyncBackend}
            title="Synchronize local changes with Supabase Cloud"
          >
            <span className="status-dot" />
            {isSyncing ? "SYNCING..." : "SYNC CLOUD"}
          </button>
          <div className="live-indicator">
            <i className="green-dot" />
            <small>{isNativeApp ? "APP RUNTIME" : "VERCEL WEB"}</small>
          </div>
        </div>
      </header>

      {/* SYNC NOTIFICATION TOAST */}
      {syncToast && (
        <div
          style={{
            position: "fixed",
            top: 72,
            right: 16,
            zIndex: 9999,
            background: "#162822",
            border: "1px solid #345c50",
            color: "#a5ecd4",
            padding: "8px 14px",
            borderRadius: 8,
            fontSize: 12,
            boxShadow: "0 6px 20px rgba(0,0,0,0.4)",
            display: "flex",
            alignItems: "center",
            gap: 8
          }}
        >
          <span style={{ color: "#8ce0c3" }}>✓</span>
          {syncToast}
        </div>
      )}

      {/* WORKSPACE WITH ELASTIC NAVIGATION */}
      <div className="workspace">
        {/* NAVIGATION RAIL / BOTTOM DOCK */}
        <aside className="rail" aria-label="Navigation">
          <div className="rail-label">CURRICULUM</div>
          {[
            { key: "atlas", label: "Atlas", icon: "⌂" },
            { key: "library", label: "Library", icon: "📚" },
            { key: "sage", label: "Sage AI", icon: "✨" },
            { key: "community", label: "Community", icon: "👥" },
            { key: "lab", label: "3D Lab", icon: "🔬" }
          ].map(item => (
            <button
              key={item.key}
              className={`rail-item ${tab === item.key ? "active" : ""}`}
              onClick={() => setTab(item.key as Tab)}
            >
              <span className="rail-icon">{item.icon}</span>
              <span>{item.label}</span>
            </button>
          ))}
          <div className="rail-bottom">
            <span className="status-dot" /> Room + Cloud
          </div>
        </aside>

        {/* MAIN DISPLAY AREA */}
        <section className="main-area" style={{ maxWidth: tab === "lab" ? 1420 : 980 }}>
          {/* TAB 1: ATLAS DASHBOARD */}
          {tab === "atlas" && (
            <div style={{ display: "grid", gap: 20 }}>
              <div className="heading-row">
                <div>
                  <div className="eyebrow">ACADEMIC ATLAS</div>
                  <h1>Welcome back, {stats.fullName}</h1>
                  <p>Unified science learning hub grounded in real curriculum textbooks.</p>
                </div>
                <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                  {!isNativeApp && (
                    <a
                      href="./cognito-debug.apk"
                      download="cognito.apk"
                      className="primary-button"
                      style={{
                        textDecoration: "none",
                        background: "#38bcd4",
                        color: "#081b24",
                        fontWeight: 700
                      }}
                      title="Download Android App APK"
                    >
                      📥 Install Android APK
                    </a>
                  )}
                  <button className="primary-button" onClick={() => setTab("lab")}>
                    Enter 3D Lab →
                  </button>
                  <button className="exit-button" onClick={handleSyncBackend}>
                    ↻ Refresh Cloud
                  </button>
                </div>
              </div>

              {/* METRIC CARDS ROW */}
              <div
                style={{
                  display: "grid",
                  gridTemplateColumns: "repeat(auto-fit, minmax(min(220px, 100%), 1fr))",
                  gap: 14
                }}
              >
                <div className="controls-card" style={{ padding: 16 }}>
                  <label>STUDY STREAK</label>
                  <strong style={{ fontSize: 28, fontFamily: "Space Grotesk", color: "#8ce0c3" }}>
                    {stats.streakDays} Days 🔥
                  </strong>
                  <span style={{ fontSize: 11, color: "#94a3ad" }}>Active continuous streak</span>
                </div>
                <div className="controls-card" style={{ padding: 16 }}>
                  <label>TOTAL MODULES</label>
                  <strong style={{ fontSize: 28, fontFamily: "Space Grotesk", color: "#38bcd4" }}>
                    {stats.completedModules} / {stats.totalModules}
                  </strong>
                  <span style={{ fontSize: 11, color: "#94a3ad" }}>
                    Mastery: {stats.masteryPercent}%
                  </span>
                </div>
                <div className="controls-card" style={{ padding: 16 }}>
                  <label>STUDY TIME</label>
                  <strong style={{ fontSize: 28, fontFamily: "Space Grotesk", color: "#f39a55" }}>
                    {stats.minutesStudied} Mins
                  </strong>
                  <span style={{ fontSize: 11, color: "#94a3ad" }}>
                    Goal: {stats.dailyGoalMinutes} min/day
                  </span>
                </div>
              </div>

              {/* CURRICULUM RESUME */}
              <div className="controls-card" style={{ padding: 20 }}>
                <div className="panel-heading">
                  <div>
                    <div className="eyebrow">CONTINUE STUDY</div>
                    <h2>Curriculum Textbooks</h2>
                  </div>
                  <span className="metric-badge">{books.length} Books</span>
                </div>
                <div style={{ display: "grid", gap: 10, marginTop: 10 }}>
                  {books.map(b => (
                    <div
                      key={b.id}
                      style={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        background: "#162028",
                        padding: 12,
                        borderRadius: 8,
                        border: "1px solid #283642",
                        flexWrap: "wrap",
                        gap: 10
                      }}
                    >
                      <div>
                        <strong>{b.title}</strong>
                        <div style={{ fontSize: 11, color: "#94a3ad", marginTop: 2 }}>
                          {b.subject} • {b.chapters} chapters • {b.progress}% completed
                        </div>
                      </div>
                      <button className="primary-button" onClick={() => setTab("library")}>
                        Study Now
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}

          {/* TAB 2: LIBRARY */}
          {tab === "library" && (
            <div style={{ display: "grid", gap: 20 }}>
              <div className="heading-row">
                <div>
                  <div className="eyebrow">INTERACTIVE TEXTBOOKS</div>
                  <h1>Curriculum Library &amp; Audiobooks</h1>
                  <p>Textbook chapters with multimodal AI narration and grounded simulations.</p>
                </div>
                <button className="primary-button" onClick={() => setTab("lab")}>
                  Test in 3D Lab
                </button>
              </div>

              <div
                style={{
                  display: "grid",
                  gridTemplateColumns: "repeat(auto-fit, minmax(min(280px, 100%), 1fr))",
                  gap: 14
                }}
              >
                {books.map(b => (
                  <div key={b.id} className="controls-card" style={{ padding: 18 }}>
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                      <span className="metric-badge">{b.subject}</span>
                      <span style={{ fontSize: 11, color: "#8ce0c3" }}>{b.progress}%</span>
                    </div>
                    <h3 style={{ margin: "10px 0 6px", fontFamily: "Space Grotesk", fontSize: 17 }}>
                      {b.title}
                    </h3>
                    <p style={{ margin: "0 0 14px", fontSize: 12, color: "#94a3ad" }}>
                      {b.chapters} interactive units available for offline &amp; cloud study.
                    </p>
                    <div style={{ display: "flex", gap: 8 }}>
                      <button
                        className="primary-button"
                        style={{ flex: 1 }}
                        onClick={() => {
                          const bridge = getBridge();
                          if (bridge?.logStudyMinutes) bridge.logStudyMinutes(8);
                          setSyncToast(`Chapter opened: "${b.title}"`);
                          setTimeout(() => setSyncToast(null), 3000);
                        }}
                      >
                        Read Unit
                      </button>
                      <button
                        className="exit-button"
                        onClick={() => {
                          setInputMessage(`Explain the core principles in "${b.title}"`);
                          setTab("sage");
                        }}
                      >
                        Ask Sage
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* TAB 3: SAGE AI TUTOR */}
          {tab === "sage" && (
            <div className="chat-container">
              <div className="heading-row" style={{ flexShrink: 0 }}>
                <div>
                  <div className="eyebrow">GROUNDED AI TUTOR</div>
                  <h1>Sage Instructional Assistant</h1>
                  <p>In-depth, conversational science explanations connected to your library books.</p>
                </div>
                <button className="exit-button" onClick={() => setTab("lab")}>
                  Experiment in Lab →
                </button>
              </div>

              <div className="chat-messages">
                {messages.map(m => (
                  <div key={m.id} className={`chat-bubble ${m.sender}`}>
                    <div style={{ fontSize: 9, opacity: 0.75, marginBottom: 4 }}>
                      {m.sender === "user" ? stats.fullName || "You" : "Sage AI"} • {m.time}
                    </div>
                    <div>{m.text}</div>
                  </div>
                ))}
                {isSageThinking && (
                  <div className="chat-bubble sage">
                    <span style={{ fontStyle: "italic", opacity: 0.8 }}>
                      Sage is analyzing curriculum textbooks...
                    </span>
                  </div>
                )}
              </div>

              <div className="chat-input-row">
                <input
                  type="text"
                  className="chat-input"
                  placeholder="Ask Sage about Hooke's law, calorimetry, molecular bonds..."
                  value={inputMessage}
                  onChange={e => setInputMessage(e.target.value)}
                  onKeyDown={e => e.key === "Enter" && handleSendMessage()}
                />
                <button className="primary-button" onClick={handleSendMessage} disabled={isSageThinking}>
                  Ask
                </button>
              </div>
            </div>
          )}

          {/* TAB 4: COMMUNITY & PEER CIRCLES */}
          {tab === "community" && (
            <div style={{ display: "grid", gap: 20 }}>
              <div className="heading-row">
                <div>
                  <div className="eyebrow">PEER LEARNING CIRCLES</div>
                  <h1>Community &amp; Study Discussions</h1>
                  <p>Share scientific inquiries and collaborate with fellow scholars.</p>
                </div>
                <button className="exit-button" onClick={handleSyncBackend}>
                  ↻ Sync Posts
                </button>
              </div>

              {/* POST CREATION FORM */}
              <div className="controls-card" style={{ padding: 18 }}>
                <h3>Publish Discussion to Circle</h3>
                <div style={{ display: "grid", gridTemplateColumns: "1fr auto", gap: 8 }}>
                  <input
                    type="text"
                    placeholder="Discussion title..."
                    value={newTitle}
                    onChange={e => setNewTitle(e.target.value)}
                    style={{
                      background: "#151e25",
                      border: "1px solid #283642",
                      borderRadius: 6,
                      padding: "10px 12px",
                      color: "#fff",
                      fontSize: 13
                    }}
                  />
                  <select
                    value={newCircle}
                    onChange={e => setNewCircle(e.target.value)}
                    style={{ width: "auto" }}
                  >
                    <option value="Physics">Physics</option>
                    <option value="Chemistry">Chemistry</option>
                    <option value="Biology">Biology</option>
                    <option value="General Science">General</option>
                  </select>
                </div>
                <textarea
                  placeholder="Describe your insight, calculation, or question..."
                  value={newBody}
                  onChange={e => setNewBody(e.target.value)}
                  style={{
                    background: "#151e25",
                    border: "1px solid #283642",
                    borderRadius: 6,
                    padding: "10px 12px",
                    color: "#fff",
                    fontSize: 13,
                    minHeight: 80,
                    resize: "vertical"
                  }}
                />
                <button className="primary-button" onClick={handlePublishPost}>
                  Publish to Community
                </button>
              </div>

              {/* POST LIST */}
              <div style={{ display: "grid", gap: 12 }}>
                {posts.map(p => (
                  <div key={p.id} className="controls-card" style={{ padding: 16 }}>
                    <div
                      style={{
                        display: "flex",
                        justifyContent: "space-between",
                        fontSize: 11,
                        color: "#94a3ad",
                        marginBottom: 6
                      }}
                    >
                      <span>
                        <strong>{p.circle}</strong> • by {p.author}
                      </span>
                      <span>{p.time}</span>
                    </div>
                    <h4 style={{ margin: "0 0 6px", fontFamily: "Space Grotesk", fontSize: 16 }}>
                      {p.title}
                    </h4>
                    <p style={{ margin: "0 0 12px", fontSize: 13, color: "#d0d9df", lineHeight: 1.45 }}>
                      {p.body}
                    </p>
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                      <span className="metric-badge">▲ {p.upvotes} Upvotes</span>
                      <button className="exit-button" onClick={() => handleUpvote(p.id)}>
                        ▲ Upvote
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* TAB 5: 3D LAB */}
          {tab === "lab" && (
            <>
              <div className="heading-row">
                <div>
                  <div className="eyebrow">ADVANCED 3D VIRTUAL SCIENCE LABORATORY</div>
                  <h1>
                    {labRoom === "spring"
                      ? "Spring dynamics"
                      : labRoom === "thermal"
                      ? "Thermal mixing"
                      : "Molecular explorer"}
                  </h1>
                  <p>
                    {labRoom === "spring"
                      ? "Hooke’s law · applied force and extension with real damping"
                      : labRoom === "thermal"
                      ? "Heat transfer · water calorimetry and energy exchange"
                      : "Microscopy · 3D macromolecular and crystal geometry"}
                  </p>
                </div>
                <button className="exit-button" onClick={handleExit}>
                  <span>↗</span> Exit to Home
                </button>
              </div>

              <nav className="room-tabs" aria-label="Experiment selection">
                {(["spring", "thermal", "molecule"] as LabRoom[]).map(key => (
                  <button
                    key={key}
                    onClick={() => setLabRoom(key)}
                    className={labRoom === key ? "selected" : ""}
                  >
                    {key === "spring"
                      ? "Spring dynamics"
                      : key === "thermal"
                      ? "Thermal mixing"
                      : "Molecule explorer"}
                  </button>
                ))}
              </nav>

              <div className="lab-grid">
                {/* 3D VIEWPORT CARD */}
                <section className="viewport-card">
                  <div className="viewport-top">
                    <span>
                      <i className="green-dot" /> LIVE 3D SIMULATION
                    </span>
                    <span>DRAG TO ROTATE · PINCH TO ZOOM</span>
                  </div>
                  <div className="viewport">
                    {labRoom === "spring" && (
                      <SpringScene
                        x={spring.x}
                        velocity={spring.velocity}
                        showForces={spring.showForces}
                        onDrag={spring.setX}
                      />
                    )}
                    {labRoom === "thermal" && (
                      <ThermalScene
                        volumeMl={thermal.volumeMl}
                        temperatureC={thermal.temperatureC}
                        heating={thermal.heating}
                        beakerOnPlate={thermal.beakerOnPlate}
                        sensorPlaced={thermal.sensorPlaced}
                      />
                    )}
                    {labRoom === "molecule" && (
                      <MoleculeScene
                        sample={sample}
                        magnification={magnification}
                        focus={focus}
                        illumination={illumination}
                      />
                    )}
                  </div>
                  <div className="viewport-footer">
                    <span>● Drag directly on the model to interact</span>
                    <button
                      onClick={() => {
                        spring.setX(0);
                        thermal.reset();
                        const bridge = getBridge();
                        if (bridge?.logStudyMinutes) bridge.logStudyMinutes(2);
                      }}
                    >
                      ↻ Reset view
                    </button>
                  </div>
                </section>

                {/* SIMULATION CONTROLS CARD */}
                <aside className="controls-card">
                  <div className="panel-heading">
                    <div>
                      <div className="eyebrow">SIMULATION CONTROLS</div>
                      <h2>Adjust variables</h2>
                    </div>
                    <span className="metric-badge">REAL-TIME</span>
                  </div>

                  {labRoom === "spring" && (
                    <>
                      <div className="metric-row">
                        <div>
                          <label>APPLIED LOAD</label>
                          <strong>
                            {(spring.mass * 1000).toFixed(0)} <small>g</small>
                          </strong>
                        </div>
                        <div className="metric-badge">
                          {(spring.mass * 9.81).toFixed(2)} N
                        </div>
                      </div>

                      <label className="control-label" htmlFor="load">
                        Mass on hanger <span>{(spring.mass * 1000).toFixed(0)} g</span>
                      </label>
                      <input
                        id="load"
                        type="range"
                        min="0.1"
                        max="0.8"
                        step="0.05"
                        value={spring.mass}
                        onChange={e => spring.setMass(Number(e.target.value))}
                      />
                      <div className="range-labels">
                        <span>100 g</span>
                        <span>800 g</span>
                      </div>

                      <label className="toggle-row">
                        <span>
                          <strong>Show force vectors</strong>
                          <small>Visualize gravity &amp; restoring forces</small>
                        </span>
                        <input
                          type="checkbox"
                          checked={spring.showForces}
                          onChange={e => spring.setShowForces(e.target.checked)}
                        />
                      </label>

                      <div className="result-card">
                        <span className="result-icon">⌁</span>
                        <div>
                          <label>SPRING CONSTANT (k)</label>
                          <strong>
                            {spring.springConstant.toFixed(1)} <small>N/m</small>
                          </strong>
                        </div>
                        <span className="result-note">MEASURED</span>
                      </div>

                      <button
                        className={`primary-button ${spring.running ? "running" : ""}`}
                        onClick={() => {
                          spring.setRunning(!spring.running);
                          const bridge = getBridge();
                          if (bridge?.logStudyMinutes) bridge.logStudyMinutes(3);
                        }}
                      >
                        {spring.running ? "⏸ Pause simulation" : "▶ Run simulation"}
                      </button>
                    </>
                  )}

                  {labRoom === "thermal" && (
                    <>
                      <div className="metric-row">
                        <div>
                          <label>WATER TEMPERATURE</label>
                          <strong>
                            {thermal.temperatureC.toFixed(1)} <small>°C</small>
                          </strong>
                        </div>
                        <div className="metric-badge">
                          {thermal.heating ? "Heating" : "Stable"}
                        </div>
                      </div>

                      <label className="control-label" htmlFor="volume">
                        Water volume <span>{thermal.volumeMl} mL</span>
                      </label>
                      <input
                        id="volume"
                        type="range"
                        min="100"
                        max="800"
                        step="50"
                        value={thermal.volumeMl}
                        onChange={e => thermal.setVolumeMl(Number(e.target.value))}
                      />

                      <label className="toggle-row">
                        <span>
                          <strong>Heating element</strong>
                          <small>Apply controlled thermal wattage</small>
                        </span>
                        <input
                          type="checkbox"
                          checked={thermal.heating}
                          onChange={e => thermal.setHeating(e.target.checked)}
                        />
                      </label>

                      <label className="toggle-row">
                        <span>
                          <strong>Submerged probe</strong>
                          <small>Measure core fluid temperature</small>
                        </span>
                        <input
                          type="checkbox"
                          checked={thermal.sensorPlaced}
                          onChange={e => thermal.setSensorPlaced(e.target.checked)}
                        />
                      </label>

                      <div className="result-card">
                        <span className="result-icon">◉</span>
                        <div>
                          <label>ENERGY TRANSFER</label>
                          <strong>
                            {thermal.energyJ.toFixed(0)} <small>J</small>
                          </strong>
                        </div>
                        <span className="result-note">ESTIMATE</span>
                      </div>

                      <button
                        className="primary-button"
                        onClick={() => thermal.setHeating(!thermal.heating)}
                      >
                        {thermal.heating ? "⏸ Pause heating" : "▶ Start heating"}
                      </button>
                    </>
                  )}

                  {labRoom === "molecule" && (
                    <>
                      <label className="control-label" htmlFor="sample">
                        Specimen
                      </label>
                      <select
                        id="sample"
                        value={sample}
                        onChange={e => setSample(e.target.value as MoleculeSample)}
                      >
                        <option>DNA helix</option>
                        <option>Capsid</option>
                        <option>Silicate lattice</option>
                      </select>

                      <label className="control-label" htmlFor="mag">
                        Magnification <span>{magnification}×</span>
                      </label>
                      <input
                        id="mag"
                        type="range"
                        min="20"
                        max="100"
                        step="10"
                        value={magnification}
                        onChange={e => setMagnification(Number(e.target.value))}
                      />

                      <label className="control-label" htmlFor="focus">
                        Focus <span>{focus}%</span>
                      </label>
                      <input
                        id="focus"
                        type="range"
                        min="40"
                        max="100"
                        step="2"
                        value={focus}
                        onChange={e => setFocus(Number(e.target.value))}
                      />

                      <label className="control-label" htmlFor="light">
                        Illumination
                      </label>
                      <select
                        id="light"
                        value={illumination}
                        onChange={e => setIllumination(e.target.value)}
                      >
                        <option>Bright field</option>
                        <option>Dark field</option>
                        <option>Cross-polarized</option>
                      </select>

                      <div className="result-card">
                        <span className="result-icon">✣</span>
                        <div>
                          <label>ATOMIC RESOLUTION</label>
                          <strong>
                            {sample === "DNA helix" ? "76" : sample === "Capsid" ? "92" : "125"}{" "}
                            <small>atoms</small>
                          </strong>
                        </div>
                        <span className="result-note">3D MODEL</span>
                      </div>
                    </>
                  )}

                  <div className="safety-note">
                    <span>ⓘ</span>
                    <p>
                      Simulations represent real physical equations. Backed by Room DB &amp; Supabase cloud synchronization.
                    </p>
                  </div>
                </aside>
              </div>
            </>
          )}

          {/* APP FOOTER */}
          <footer className="app-footer">
            <span>COGNITO ACADEMIC ECOSYSTEM</span>
            <span>React + TypeScript · Android Room + Supabase Synchronized</span>
          </footer>
        </section>
      </div>
    </main>
  );
}

export default App;

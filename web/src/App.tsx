import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import {
  Activity, ArrowRight, BookOpen, Bot, Check, ChevronRight, CircleHelp,
  Code2, GraduationCap, LogOut, Menu, MessageCircle, Send, ShieldCheck,
  Sparkles, Target, Trophy, UserRound, X, Zap,
} from "lucide-react";
import {
  createUserWithEmailAndPassword, onAuthStateChanged, signInWithEmailAndPassword,
  signInWithPopup, signOut, updateProfile, type User,
} from "firebase/auth";
import {
  doc, getDoc, onSnapshot, serverTimestamp, setDoc, collection, query,
  orderBy, limit, addDoc,
} from "firebase/firestore";
import { aiModel, appCheckReady, auth, db, firebaseConfigured, googleProvider } from "./firebase";

type Lesson = { id: string; title: string; subject: string; level: string; duration: string; description: string; icon: string };
type ChatMessage = { role: "user" | "model"; text: string };
const lessons: Lesson[] = [
  { id: "python-basics", title: "Python Foundations", subject: "Programming", level: "Beginner", duration: "20 min", description: "Variables, data types, conditions and loops.", icon: "⌘" },
  { id: "data-structures", title: "Data Structures", subject: "Computer Science", level: "Intermediate", duration: "30 min", description: "Understand arrays, stacks, queues and hash maps.", icon: "▤" },
  { id: "machine-learning", title: "Machine Learning Basics", subject: "AI & ML", level: "Beginner", duration: "25 min", description: "Learn datasets, features, training and evaluation.", icon: "◈" },
  { id: "web-development", title: "Web Development", subject: "Development", level: "Intermediate", duration: "35 min", description: "Explore HTML, CSS, JavaScript and modern web apps.", icon: "⌘" },
];

function AuthPanel() {
  const [mode, setMode] = useState<"login" | "signup">("login");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (!auth) return;
    setBusy(true); setError("");
    try {
      if (mode === "signup") {
        const credential = await createUserWithEmailAndPassword(auth, email, password);
        if (name.trim()) await updateProfile(credential.user, { displayName: name.trim() });
      } else {
        await signInWithEmailAndPassword(auth, email, password);
      }
    } catch (e) { setError(e instanceof Error ? e.message : "Authentication failed."); }
    finally { setBusy(false); }
  };
  const google = async () => {
    if (!auth) return;
    setBusy(true); setError("");
    try { await signInWithPopup(auth, googleProvider); }
    catch (e) { setError(e instanceof Error ? e.message : "Google sign-in failed."); }
    finally { setBusy(false); }
  };
  return (
    <main className="auth-page">
      <div className="auth-glow" />
      <section className="auth-card">
        <Brand />
        <div className="auth-intro"><span className="eyebrow">YOUR LEARNING JOURNEY STARTS HERE</span><h1>Learn without<br /><em>limits.</em></h1><p>One focused space for learning, building skills and growing with AI.</p></div>
        <div className="auth-tabs"><button className={mode === "login" ? "active" : ""} onClick={() => setMode("login")}>Sign in</button><button className={mode === "signup" ? "active" : ""} onClick={() => setMode("signup")}>Create account</button></div>
        <form onSubmit={submit} className="auth-form">
          {mode === "signup" && <label>Your name<input value={name} onChange={e => setName(e.target.value)} placeholder="How should we call you?" required /></label>}
          <label>Email address<input type="email" value={email} onChange={e => setEmail(e.target.value)} placeholder="you@example.com" required /></label>
          <label>Password<input type="password" value={password} onChange={e => setPassword(e.target.value)} placeholder="At least 6 characters" minLength={6} required /></label>
          {error && <p className="error">{error}</p>}
          <button className="primary-btn full" disabled={busy}>{busy ? "Please wait…" : mode === "login" ? "Sign in" : "Create account"} <ArrowRight size={17} /></button>
        </form>
        <div className="or"><span />or continue with<span /></div>
        <button className="google-btn" onClick={google} disabled={busy}><b>G</b> Continue with Google</button>
        <p className="auth-foot"><ShieldCheck size={14} /> Secure sign-in powered by Firebase</p>
      </section>
      <aside className="auth-side"><div className="orbit orbit-one" /><div className="orbit orbit-two" /><div className="side-content"><div className="side-mark"><Sparkles size={24} /></div><span className="eyebrow">MEET YOUR AI LEARNING COMPANION</span><h2>Small steps.<br /><em>Big futures.</em></h2><p>Personalised learning, thoughtful guidance and a little momentum every day.</p><div className="side-stats"><div><strong>01</strong><span>Learn</span></div><div><strong>02</strong><span>Practice</span></div><div><strong>03</strong><span>Grow</span></div></div></div></aside>
    </main>
  );
}

function Brand() { return <div className="brand"><span className="brand-symbol"><Sparkles size={19} /></span><span>ARISEN<small>LEARN · BUILD · RISE</small></span></div>; }

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [profile, setProfile] = useState<Record<string, unknown> | null>(null);
  const [active, setActive] = useState("Overview");
  const [mobileMenu, setMobileMenu] = useState(false);
  const [progress, setProgress] = useState<string[]>([]);
  const [messages, setMessages] = useState<ChatMessage[]>([{ role: "model", text: "Hi! I'm your ARISEN learning tutor. What are you curious about today?" }]);
  const [prompt, setPrompt] = useState("");
  const [sending, setSending] = useState(false);
  const [notice, setNotice] = useState("");
  const chatEnd = useRef<HTMLDivElement>(null);
  const firstName = useMemo(() => String(profile?.displayName || user?.displayName || "Learner").split(" ")[0], [profile, user]);

  useEffect(() => {
    if (!auth) { setAuthReady(true); return; }
    return onAuthStateChanged(auth, async current => {
      setUser(current); setAuthReady(true);
      if (!current || !db) { setProfile(null); return; }
      const ref = doc(db, "users", current.uid);
      const snapshot = await getDoc(ref);
      if (!snapshot.exists()) {
        const initial = {
          userId: current.uid,
          displayName: (current.displayName || "ARISEN Scholar").slice(0, 80),
          email: (current.email || "").slice(0, 120),
          educationalLevel: "Higher Secondary",
          boardOrUniversity: "Not specified",
          classOrCourse: "Self-paced learning",
          preferredLanguage: "English",
          xpPoints: 0,
          streakDays: 0,
          onboardingDone: false,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        await setDoc(ref, initial);
        setProfile(initial);
      } else setProfile(snapshot.data());
    });
  }, []);

  useEffect(() => {
    if (!user || !db) { setProgress([]); return; }
    const q = query(collection(db, "users", user.uid, "syllabusProgress"), orderBy("updatedAt", "desc"), limit(30));
    return onSnapshot(q, snap => setProgress(snap.docs.filter(d => d.data().completed === true).map(d => d.id)));
  }, [user]);

  useEffect(() => { chatEnd.current?.scrollIntoView({ behavior: "smooth" }); }, [messages, sending]);

  const completeLesson = async (lesson: Lesson) => {
    if (!user || !db) return;
    try {
      const ref = doc(db, "users", user.uid, "syllabusProgress", lesson.id);
      const old = await getDoc(ref);
      await setDoc(ref, {
        userId: user.uid, board: "ARISEN", subject: lesson.subject, chapter: lesson.title,
        completed: true, masteryScore: 100,
        createdAt: old.exists() ? old.data().createdAt : serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      setNotice("Lesson marked complete. Your progress is saved.");
      window.setTimeout(() => setNotice(""), 3200);
    } catch (e) { setNotice(e instanceof Error ? e.message : "Could not save lesson progress."); }
  };

  const sendPrompt = async (event: FormEvent) => {
    event.preventDefault();
    const question = prompt.trim();
    if (!question || sending) return;
    setPrompt("");
    setMessages(prev => [...prev, { role: "user", text: question }]);
    setSending(true);
    try {
      if (!aiModel) throw new Error("AI Tutor setup is incomplete. Add the Firebase web App Check site key and enable Firebase AI Logic for this project.");
      const history = messages.slice(-12).map(m => ({ role: m.role, parts: [{ text: m.text }] }));
      const chat = aiModel.startChat({ history });
      const result = await chat.sendMessage(question);
      const answer = result.response.text() || "I couldn't generate a response. Please try again.";
      setMessages(prev => [...prev, { role: "model", text: answer }]);
      if (db && user) await addDoc(collection(db, "users", user.uid, "tutorSessions"), { question, answer, createdAt: serverTimestamp() });
    } catch (e) {
      setMessages(prev => [...prev, { role: "model", text: e instanceof Error ? e.message : "Something went wrong. Please try again." }]);
    } finally { setSending(false); }
  };

  if (!firebaseConfigured) return <SetupScreen />;
  if (!authReady) return <div className="loading-screen"><div className="loader" /><span>Preparing your learning space…</span></div>;
  if (!user) return <AuthPanel />;

  const nav = [
    { name: "Overview", icon: Activity }, { name: "My lessons", icon: BookOpen },
    { name: "AI Tutor", icon: Bot }, { name: "My progress", icon: Target },
  ];
  const choose = (name: string) => { setActive(name); setMobileMenu(false); };
  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobileMenu ? "open" : ""}`}>
        <Brand />
        <div className="side-label">WORKSPACE</div>
        <nav>{nav.map(item => <button key={item.name} className={active === item.name ? "selected" : ""} onClick={() => choose(item.name)}><item.icon size={18} />{item.name}{active === item.name && <ChevronRight size={15} />}</button>)}</nav>
        <div className="sidebar-bottom"><div className="mini-profile"><div className="avatar">{firstName.charAt(0).toUpperCase()}</div><div><strong>{firstName}</strong><small>ARISEN learner</small></div></div><button className="logout" onClick={() => auth && signOut(auth)}><LogOut size={16} /> Sign out</button></div>
      </aside>
      {mobileMenu && <button className="mobile-scrim" onClick={() => setMobileMenu(false)} aria-label="Close menu" />}
      <main className="main-area">
        <header className="topbar"><button className="menu-btn" onClick={() => setMobileMenu(!mobileMenu)}><Menu /></button><div className="breadcrumb">Workspace <span>/</span> <b>{active}</b></div><div className="topbar-right"><span className="online-dot" /> All systems ready <div className="top-avatar">{firstName.charAt(0).toUpperCase()}</div></div></header>
        <div className="page-content">
          {notice && <div className="toast"><Check size={16} />{notice}</div>}
          {active === "Overview" && <><div className="welcome-row"><div><span className="eyebrow">YOUR PERSONAL LEARNING SPACE</span><h1>Good to see you, {firstName} <span>✦</span></h1><p>Keep your curiosity moving. One lesson at a time.</p></div><div className="date-chip"><Sparkles size={16} /> Your next chapter starts now</div></div><section className="hero-card"><div className="hero-copy"><span className="hero-tag"><Zap size={13} /> LEARN AT YOUR PACE</span><h2>Turn curiosity<br />into <em>capability.</em></h2><p>Your AI tutor is ready when you are. Ask questions, explore concepts and build real understanding.</p><button className="light-btn" onClick={() => choose("AI Tutor")}>Meet your AI tutor <ArrowRight size={16} /></button></div><div className="hero-art"><div className="planet"><GraduationCap size={58} /></div><div className="float-card float-one"><Sparkles size={15} /> Personalised learning</div><div className="float-card float-two"><Trophy size={15} /> Every step counts</div></div></section><div className="section-heading"><div><span className="eyebrow">YOUR MOMENTUM</span><h2>Learning at a glance</h2></div><button className="text-btn" onClick={() => choose("My progress")}>View progress <ArrowRight size={15} /></button></div><div className="stats-grid"><Stat icon={<BookOpen />} label="Lessons completed" value={String(progress.length)} note="Keep building your streak" /><Stat icon={<Target />} label="Learning goal" value="Daily" note="A little progress each day" /><Stat icon={<Zap />} label="XP earned" value={String(Number(profile?.xpPoints || 0))} note="Experience points" /></div><div className="section-heading"><div><span className="eyebrow">PICK UP SOMETHING NEW</span><h2>Explore learning paths</h2></div><button className="text-btn" onClick={() => choose("My lessons")}>All lessons <ArrowRight size={15} /></button></div><div className="lesson-grid">{lessons.slice(0,3).map(lesson => <LessonCard key={lesson.id} lesson={lesson} done={progress.includes(lesson.id)} onOpen={() => choose("My lessons")} />)}</div></>}
          {active === "My lessons" && <><PageTitle eyebrow="GROW YOUR SKILLS" title="My lessons" subtitle="Short, focused learning paths designed to help you move forward." /><div className="lesson-grid">{lessons.map(lesson => <LessonCard key={lesson.id} lesson={lesson} done={progress.includes(lesson.id)} onOpen={() => completeLesson(lesson)} actionLabel={progress.includes(lesson.id) ? "Completed" : "Mark complete"} />)}</div><p className="helper-note">Lessons are starter learning modules. More subjects and interactive exercises can be added as we port the Android learning catalogue.</p></>}
          {active === "AI Tutor" && <><PageTitle eyebrow="ASK. EXPLORE. UNDERSTAND." title="Your AI tutor" subtitle="A patient study partner for concepts, coding questions and practice." /><section className="chat-card"><div className="chat-head"><div className="chat-avatar"><Bot /></div><div><strong>ARISEN AI Tutor</strong><small><span className="online-dot" /> Ready to help you learn</small></div><span className="powered">POWERED BY GEMINI</span></div><div className="chat-messages">{messages.map((m,i) => <div key={i} className={`message ${m.role}`}><div className="message-icon">{m.role === "model" ? <Bot size={16} /> : <UserRound size={16} />}</div><div className="message-bubble">{m.text}</div></div>)}{sending && <div className="message model"><div className="message-icon"><Bot size={16} /></div><div className="message-bubble typing"><i /><i /><i /></div></div>}<div ref={chatEnd} /></div><form className="chat-compose" onSubmit={sendPrompt}><input value={prompt} onChange={e => setPrompt(e.target.value)} placeholder="Ask anything you're learning…" /><button disabled={!prompt.trim() || sending}><Send size={17} /></button></form><p className="chat-disclaimer"><CircleHelp size={13} /> AI can make mistakes. Verify important information.</p></section></>}
          {active === "My progress" && <><PageTitle eyebrow="EVERY STEP COUNTS" title="Your progress" subtitle="Your learning history, saved in your ARISEN account." /><div className="progress-overview"><div className="progress-icon"><Trophy size={30} /></div><div><span className="eyebrow">COMPLETED LESSONS</span><h2>{progress.length} <small>/ {lessons.length}</small></h2><p>You're building a learning habit. Keep going!</p></div><div className="progress-ring"><strong>{Math.round(progress.length / lessons.length * 100)}%</strong><span>complete</span></div></div><div className="progress-list">{lessons.map(l => <div className="progress-item" key={l.id}><span className={progress.includes(l.id) ? "check done" : "check"}>{progress.includes(l.id) ? <Check size={14} /> : <BookOpen size={14} />}</span><div><strong>{l.title}</strong><small>{l.subject}</small></div><span className={progress.includes(l.id) ? "status done-text" : "status"}>{progress.includes(l.id) ? "Completed" : "Not started"}</span></div>)}</div></>}
        </div>
      </main>
    </div>
  );
}

function Stat({ icon, label, value, note }: { icon: React.ReactNode; label: string; value: string; note: string }) {
  return <div className="stat-card"><div className="stat-icon">{icon}</div><span>{label}</span><strong>{value}</strong><small>{note}</small></div>;
}
function LessonCard({ lesson, done, onOpen, actionLabel }: { lesson: Lesson; done: boolean; onOpen: () => void; actionLabel?: string }) {
  return <article className="lesson-card"><div className="lesson-top"><span className="lesson-icon">{lesson.icon}</span><span className="level">{lesson.level}</span></div><span className="lesson-subject">{lesson.subject}</span><h3>{lesson.title}</h3><p>{lesson.description}</p><div className="lesson-bottom"><span><BookOpen size={14} /> {lesson.duration}</span><button onClick={onOpen} className={done ? "done-action" : ""}>{actionLabel || "Explore"} {done ? <Check size={14} /> : <ArrowRight size={14} />}</button></div></article>;
}
function PageTitle({ eyebrow, title, subtitle }: { eyebrow: string; title: string; subtitle: string }) {
  return <div className="page-title"><span className="eyebrow">{eyebrow}</span><h1>{title}</h1><p>{subtitle}</p></div>;
}
function SetupScreen() {
  return <div className="setup-screen"><Brand /><div className="setup-card"><div className="setup-icon"><ShieldCheck /></div><span className="eyebrow">ONE QUICK SETUP STEP</span><h1>Connect your Firebase web app</h1><p>The web frontend is ready for configuration. Register a Web app in your existing Firebase project, then copy its config values into <code>web/.env</code>.</p><ol><li>Open Firebase Console → Project settings → General → Your apps.</li><li>Choose <b>Add app</b> → Web, and register <b>ARISEN Web</b>.</li><li>Copy the Firebase config into the environment variables shown in <code>web/.env.example</code>.</li><li>Set a Web App Check reCAPTCHA v3 site key to enable the AI tutor.</li></ol><a href="https://console.firebase.google.com/" target="_blank" rel="noreferrer">Open Firebase Console <ArrowRight size={15} /></a></div></div>;
}
// SONORA API: contas, músicas, álbuns e clipes compartilhados entre todos os usuários.
// Banco: D1 (binding DB). Arquivos de áudio, vídeo e capa: R2 (binding FILES).

const enc = new TextEncoder();
const CORS = { "access-control-allow-origin": "*", "access-control-allow-headers": "authorization,content-type", "access-control-allow-methods": "GET,POST,PUT,DELETE,OPTIONS" };
const json = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { "content-type": "application/json", ...CORS } });
const fail = (m, s = 400) => json({ error: m }, s);

const hex = (b) => [...new Uint8Array(b)].map((x) => x.toString(16).padStart(2, "0")).join("");
const unhex = (h) => new Uint8Array(h.match(/../g).map((x) => parseInt(x, 16)));
const rand = (n) => hex(crypto.getRandomValues(new Uint8Array(n)));

async function hashPass(pass, saltHex) {
  const key = await crypto.subtle.importKey("raw", enc.encode(pass), "PBKDF2", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt: unhex(saltHex), iterations: 100000 }, key, 256);
  return hex(bits);
}
async function uidOf(email) {
  return hex(await crypto.subtle.digest("SHA-256", enc.encode("sonora:" + email))).slice(0, 16);
}
const okEmail = (e) => typeof e === "string" && e.length <= 120 && /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(e);
const clip = (s, n) => String(s ?? "").slice(0, n);
const safeKey = (k) => /^(audio|video|image)\/[a-f0-9]{16}\/[a-f0-9-]{36}\.[a-z0-9]{1,5}$/.test(k);

async function authed(req, env) {
  const h = req.headers.get("authorization") || "";
  const t = h.startsWith("Bearer ") ? h.slice(7) : "";
  if (!t) return null;
  const s = await env.DB.prepare("SELECT s.email, a.uid FROM sessions s JOIN accounts a ON a.email = s.email WHERE s.token = ?").bind(t).first();
  return s || null;
}

// ── avisos (viram notificação no celular) ──
const nameOf = async (env, email) => (await env.DB.prepare("SELECT name FROM accounts WHERE email = ?").bind(email).first())?.name || "Alguém";
async function notify(env, email, kind, title, body) {
  await env.DB.prepare("INSERT INTO notifs (email, kind, title, body, created) VALUES (?,?,?,?,?)").bind(email, kind, clip(title, 80), clip(body, 160), Date.now()).run();
}
// Lançamento de quem a pessoa segue (não repete o mesmo artista em 10 minutos).
async function fanout(env, me, body) {
  const title = await nameOf(env, me.email);
  const now = Date.now();
  await env.DB.prepare("INSERT INTO notifs (email, kind, title, body, created) SELECT f.follower, 'release', ?, ?, ? FROM follows f WHERE f.artist_uid = ? AND NOT EXISTS (SELECT 1 FROM notifs n WHERE n.email = f.follower AND n.kind = 'release' AND n.title = ? AND n.created > ?)")
    .bind(clip(title, 80), clip(body, 160), now, me.uid, clip(title, 80), now - 600000).run();
}
const MILESTONES = [10, 50, 100, 500, 1000, 5000, 10000, 50000];

async function dropFiles(env, keys) {
  for (const k of keys) if (k && safeKey(k)) { try { await env.FILES.delete(k); } catch (_) {} }
}

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    const path = url.pathname;
    const m = req.method;
    if (m === "OPTIONS") return new Response(null, { status: 204, headers: CORS });

    // ── site do SONORA (página inicial e link de compartilhar) ──
    if ((path === "/baixar" || path === "/") && m === "GET") {
      const esc = (s) => String(s).replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]));
      const raw = clip(url.searchParams.get("t") || "", 140);
      const msg = esc(raw || "Música independente, de graça.");
      const apk = "https://github.com/hernandesslr-svg/SONORA/releases/download/sonora-apk/SONORA.apk";
      const shared = raw ? `<div class="share">${esc(raw)}</div>` : "";
      const html = `<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>SONORA · música independente</title><meta name="theme-color" content="#0B0A0E">
<meta property="og:title" content="SONORA"><meta property="og:description" content="${msg}"><meta property="og:type" content="website">
<meta name="description" content="SONORA: o app de música para quem faz e ouve música independente. Grátis para Android.">
<style>
*{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;background:#0B0A0E;color:#fff;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;line-height:1.5}
a{color:inherit}.w{max-width:880px;margin:0 auto;padding:0 22px}
nav{display:flex;align-items:center;justify-content:space-between;padding:20px 0}
.logo{font-weight:800;letter-spacing:5px;font-size:20px;background:linear-gradient(90deg,#FF8A1F,#EC6A3E);-webkit-background-clip:text;background-clip:text;color:transparent}
nav a.s{color:#A29DAD;text-decoration:none;font-size:15px;margin-left:18px}
.hero{padding:56px 0 40px;text-align:center;background:radial-gradient(60% 60% at 50% 0%,rgba(255,138,31,.22),transparent)}
h1{font-size:clamp(34px,7vw,58px);line-height:1.08;margin:0 0 14px}
h1 em{font-style:normal;background:linear-gradient(90deg,#FF8A1F,#EC6A3E);-webkit-background-clip:text;background-clip:text;color:transparent}
.sub{color:#A29DAD;font-size:19px;max-width:560px;margin:0 auto 26px}
.share{display:inline-block;margin:0 0 22px;padding:12px 18px;border-radius:16px;background:#17151C;border:1px solid #2A2732;font-weight:600;font-size:18px}
.btn{display:inline-block;padding:16px 30px;border-radius:32px;background:linear-gradient(90deg,#FF8A1F,#EC6A3E);color:#fff;font-weight:700;font-size:18px;text-decoration:none}
.btn.g{background:#17151C;border:1px solid #2A2732;color:#fff;font-weight:600}
.note{color:#A29DAD;font-size:14px;margin-top:12px}
section{padding:34px 0}h2{font-size:28px;margin:0 0 6px}.lead{color:#A29DAD;margin:0 0 22px}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:14px}
.card{background:#17151C;border:1px solid #2A2732;border-radius:18px;padding:20px}
.card b{display:block;font-size:18px;margin-bottom:6px}.card span{color:#A29DAD;font-size:15px}
.n{width:34px;height:34px;border-radius:50%;background:linear-gradient(90deg,#FF8A1F,#EC6A3E);display:flex;align-items:center;justify-content:center;font-weight:800;margin-bottom:10px}
details{background:#17151C;border:1px solid #2A2732;border-radius:14px;padding:14px 18px;margin-bottom:10px}
summary{cursor:pointer;font-weight:600}details p{color:#A29DAD;margin:10px 0 0}
footer{padding:30px 0 50px;color:#6F6A7A;font-size:14px;text-align:center;border-top:1px solid #1E1C24;margin-top:20px}
</style></head><body><div class="w">
<nav><span class="logo">SONORA</span><span><a class="s" href="#artistas">Para artistas</a><a class="s" href="#duvidas">Dúvidas</a></span></nav>
<div class="hero">
<h1>Música independente,<br><em>de graça</em> e de perto.</h1>
<p class="sub">O SONORA é o app para quem faz e para quem ouve música independente. Descubra artistas novos, ouça, siga e comente.</p>
${shared}
<div><a class="btn" href="${apk}">Baixar para Android</a></div>
<div class="note">Grátis · versão para iPhone em breve</div>
</div>
<section><h2>Como funciona</h2><p class="lead">Simples, sem complicação.</p>
<div class="grid">
<div class="card"><b>Ouça e descubra</b><span>Artistas novos do seu gênero e da sua região, todos num lugar só.</span></div>
<div class="card"><b>Siga seus favoritos</b><span>Receba um aviso quando o artista que você segue lançar música, álbum ou clipe.</span></div>
<div class="card"><b>Mix de clipes</b><span>Assista aos clipes dos artistas e comente direto com eles.</span></div>
</div></section>
<section id="artistas"><h2>Você faz música?</h2><p class="lead">Publique de graça e veja quem ouve você.</p>
<div class="grid">
<div class="card"><div class="n">1</div><b>Baixe o app</b><span>Crie a conta e escolha “Artista”.</span></div>
<div class="card"><div class="n">2</div><b>Publique</b><span>Envie sua música, a capa e, se quiser, um clipe de pelo menos 1 minuto.</span></div>
<div class="card"><div class="n">3</div><b>Divulgue</b><span>Compartilhe seu perfil e acompanhe ouvintes e ouvidas.</span></div>
</div>
<p class="note">Publique só músicas suas ou que você tem autorização para usar.</p>
<div style="margin-top:16px"><a class="btn" href="${apk}">Quero publicar minhas músicas</a></div>
</section>
<section id="duvidas"><h2>Dúvidas</h2><p class="lead"></p>
<details><summary>É grátis?</summary><p>Sim. Ouvir e publicar não custa nada. No futuro vai existir um plano Premium opcional.</p></details>
<details><summary>Como instalo?</summary><p>Toque em “Baixar para Android”, abra o arquivo SONORA.apk e, se o Android pedir, permita instalar de fontes desconhecidas. Depois é só abrir e criar a conta.</p></details>
<details><summary>Tem para iPhone?</summary><p>Ainda não. Estamos preparando uma versão que abre pelo navegador do iPhone.</p></details>
<details><summary>A música que eu publicar é minha?</summary><p>Sim. Você continua sendo dona ou dono da sua música e pode apagar quando quiser, ou apagar a conta inteira em Configurações.</p></details>
</section>
<footer>SONORA · feito para a música independente</footer>
</div></body></html>`;
      return new Response(html, { headers: { "content-type": "text/html; charset=utf-8", "cache-control": "public, max-age=300" } });
    }

    try {
      // ── login ou cadastro (se a conta ainda não existe no servidor, cria) ──
      if (path === "/auth" && m === "POST") {
        const b = await req.json();
        const email = clip(b.email, 120).trim().toLowerCase();
        const pass = clip(b.password, 200);
        if (!okEmail(email) || pass.length < 4) return fail("dados inválidos");
        let acc = await env.DB.prepare("SELECT * FROM accounts WHERE email = ?").bind(email).first();
        if (!acc) {
          const salt = rand(16);
          const uid = await uidOf(email);
          await env.DB.prepare("INSERT INTO accounts (email, name, salt, hash, type, genre, created, uid) VALUES (?,?,?,?,?,?,?,?)")
            .bind(email, clip(b.name, 60) || email.split("@")[0], salt, await hashPass(pass, salt), b.type === "artist" ? "artist" : "user", clip(b.genre, 20) || "Pop", Date.now(), uid).run();
          acc = { email, uid };
        } else if ((await hashPass(pass, acc.salt)) !== acc.hash) {
          return fail("senha incorreta", 401);
        }
        const token = rand(32);
        await env.DB.prepare("INSERT INTO sessions (token, email, created) VALUES (?,?,?)").bind(token, email, Date.now()).run();
        return json({ token, uid: acc.uid });
      }

      // ── tudo que é público: o feed e os arquivos ──
      if (path === "/feed" && m === "GET") {
        const [artists, tracks, albums, posts] = await Promise.all([
          env.DB.prepare("SELECT uid, name, genre, photo_key, (SELECT COUNT(DISTINCT p.email) FROM plays p JOIN tracks t ON t.id = p.track_id WHERE t.owner = accounts.email AND p.email != accounts.email) AS listeners FROM accounts WHERE type = 'artist'").all(),
          env.DB.prepare("SELECT t.id, a.uid, t.title, t.genre, t.explicit, t.art, t.dur, t.moods, t.audio_key, t.cover_key, t.plays, t.created FROM tracks t JOIN accounts a ON a.email = t.owner ORDER BY t.created DESC LIMIT 500").all(),
          env.DB.prepare("SELECT l.id, a.uid, l.title, l.year, l.genre, l.art, l.cover_key, l.track_ids, l.created FROM albums l JOIN accounts a ON a.email = l.owner ORDER BY l.created DESC LIMIT 200").all(),
          env.DB.prepare("SELECT p.id, a.uid, p.kind, p.text, p.video_key, p.views, p.created, (SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comments FROM posts p JOIN accounts a ON a.email = p.owner ORDER BY p.created DESC LIMIT 300").all(),
        ]);
        return json({ artists: artists.results, tracks: tracks.results, albums: albums.results, posts: posts.results });
      }

      if (path.startsWith("/file/") && (m === "GET" || m === "HEAD")) {
        const key = decodeURIComponent(path.slice(6));
        if (!safeKey(key)) return fail("não encontrado", 404);
        const range = req.headers.get("range");
        let obj;
        if (range) {
          const r = /bytes=(\d*)-(\d*)/.exec(range);
          if (r) {
            const head = await env.FILES.head(key);
            if (!head) return fail("não encontrado", 404);
            const size = head.size;
            let start = r[1] === "" ? Math.max(0, size - parseInt(r[2], 10)) : parseInt(r[1], 10);
            let end = r[1] === "" || r[2] === "" ? size - 1 : Math.min(parseInt(r[2], 10), size - 1);
            if (start > end || start >= size) return new Response(null, { status: 416, headers: { "content-range": `bytes */${size}`, ...CORS } });
            obj = await env.FILES.get(key, { range: { offset: start, length: end - start + 1 } });
            return new Response(obj.body, { status: 206, headers: { "content-type": head.httpMetadata?.contentType || "application/octet-stream", "content-range": `bytes ${start}-${end}/${size}`, "content-length": String(end - start + 1), "accept-ranges": "bytes", "cache-control": "public, max-age=86400", ...CORS } });
          }
        }
        obj = await env.FILES.get(key);
        if (!obj) return fail("não encontrado", 404);
        return new Response(m === "HEAD" ? null : obj.body, { headers: { "content-type": obj.httpMetadata?.contentType || "application/octet-stream", "content-length": String(obj.size), "accept-ranges": "bytes", "cache-control": "public, max-age=86400", ...CORS } });
      }

      if (path.startsWith("/comments/") && m === "GET") {
        const pid = clip(decodeURIComponent(path.slice(10)), 40);
        const rows = await env.DB.prepare("SELECT c.id, a.uid, a.name, c.text, c.created FROM comments c JOIN accounts a ON a.email = c.email WHERE c.post_id = ? ORDER BY c.created DESC LIMIT 100").bind(pid).all();
        return json({ items: rows.results });
      }

      // ── daqui pra baixo precisa estar logado ──
      const me = await authed(req, env);
      if (!me) return fail("faça login", 401);

      if (path === "/type" && m === "POST") {
        const b = await req.json();
        const pk = b.photo_key === undefined ? null : (safeKey(String(b.photo_key)) ? String(b.photo_key) : "");
        await env.DB.prepare("UPDATE accounts SET type = ?, genre = ?, name = COALESCE(NULLIF(?, ''), name), photo_key = COALESCE(?, photo_key) WHERE email = ?")
          .bind(b.type === "artist" ? "artist" : "user", clip(b.genre, 20) || "Pop", clip(b.name, 60), pk, me.email).run();
        return json({ ok: true });
      }

      if (path === "/upload" && m === "PUT") {
        const kind = url.searchParams.get("kind");
        const ext = (url.searchParams.get("ext") || "bin").toLowerCase().replace(/[^a-z0-9]/g, "").slice(0, 5) || "bin";
        if (!["audio", "video", "image"].includes(kind)) return fail("tipo inválido");
        const len = parseInt(req.headers.get("content-length") || "0", 10);
        if (!len || len > 150 * 1024 * 1024) return fail("arquivo grande demais (máximo 150 MB)", 413);
        const key = `${kind}/${me.uid}/${crypto.randomUUID()}.${ext}`;
        await env.FILES.put(key, req.body, { httpMetadata: { contentType: req.headers.get("content-type") || "application/octet-stream" } });
        return json({ key });
      }

      if (path === "/tracks" && m === "POST") {
        const b = await req.json();
        const id = clip(b.id, 40);
        if (!id || !safeKey(b.audio_key) || !b.audio_key.includes("/" + me.uid + "/")) return fail("dados inválidos");
        if (b.cover_key && (!safeKey(b.cover_key) || !b.cover_key.includes("/" + me.uid + "/"))) return fail("capa inválida");
        const old = await env.DB.prepare("SELECT owner FROM tracks WHERE id = ?").bind(id).first();
        if (old && old.owner !== me.email) return fail("proibido", 403);
        await env.DB.prepare("INSERT INTO tracks (id, owner, title, genre, explicit, art, dur, moods, audio_key, cover_key, created) VALUES (?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET title=excluded.title, genre=excluded.genre, explicit=excluded.explicit, moods=excluded.moods")
          .bind(id, me.email, clip(b.title, 120), clip(b.genre, 20), b.explicit ? 1 : 0, b.art | 0, b.dur | 0, JSON.stringify(Array.isArray(b.moods) ? b.moods.slice(0, 3).map((x) => clip(x, 12)) : []), b.audio_key, b.cover_key || "", Date.now()).run();
        if (!old) { try { await fanout(env, me, "Nova música: " + clip(b.title, 80)); } catch (_) {} }
        return json({ ok: true });
      }
      if (path.startsWith("/tracks/") && m === "DELETE") {
        const id = decodeURIComponent(path.slice(8));
        const t = await env.DB.prepare("SELECT owner, audio_key, cover_key FROM tracks WHERE id = ?").bind(id).first();
        if (!t) return json({ ok: true });
        if (t.owner !== me.email) return fail("proibido", 403);
        await env.DB.batch([env.DB.prepare("DELETE FROM tracks WHERE id = ?").bind(id), env.DB.prepare("DELETE FROM plays WHERE track_id = ?").bind(id)]);
        await dropFiles(env, [t.audio_key, t.cover_key]);
        return json({ ok: true });
      }

      if ((path === "/albums" && m === "POST") || (path.startsWith("/albums/") && m === "PUT")) {
        const b = await req.json();
        const id = clip(b.id, 40);
        if (!id) return fail("dados inválidos");
        if (b.cover_key && (!safeKey(b.cover_key) || !b.cover_key.includes("/" + me.uid + "/"))) return fail("capa inválida");
        const old = await env.DB.prepare("SELECT owner FROM albums WHERE id = ?").bind(id).first();
        if (old && old.owner !== me.email) return fail("proibido", 403);
        const ids = Array.isArray(b.track_ids) ? b.track_ids.slice(0, 100).map((x) => clip(x, 40)) : [];
        await env.DB.prepare("INSERT INTO albums (id, owner, title, year, genre, art, cover_key, track_ids, created) VALUES (?,?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET title=excluded.title, year=excluded.year, art=excluded.art, cover_key=excluded.cover_key, track_ids=excluded.track_ids")
          .bind(id, me.email, clip(b.title, 120), b.year | 0, clip(b.genre, 20), b.art | 0, b.cover_key || "", JSON.stringify(ids), Date.now()).run();
        if (!old) { try { await fanout(env, me, "Novo álbum: " + clip(b.title, 80)); } catch (_) {} }
        return json({ ok: true });
      }
      if (path.startsWith("/albums/") && m === "DELETE") {
        const id = decodeURIComponent(path.slice(8));
        const a = await env.DB.prepare("SELECT owner, cover_key FROM albums WHERE id = ?").bind(id).first();
        if (!a) return json({ ok: true });
        if (a.owner !== me.email) return fail("proibido", 403);
        await env.DB.prepare("DELETE FROM albums WHERE id = ?").bind(id).run();
        await dropFiles(env, [a.cover_key]);
        return json({ ok: true });
      }

      if (path === "/posts" && m === "POST") {
        const b = await req.json();
        const id = clip(b.id, 40);
        if (!id || (b.video_key && (!safeKey(b.video_key) || !b.video_key.includes("/" + me.uid + "/")))) return fail("dados inválidos");
        const old = await env.DB.prepare("SELECT owner FROM posts WHERE id = ?").bind(id).first();
        if (old && old.owner !== me.email) return fail("proibido", 403);
        await env.DB.prepare("INSERT OR IGNORE INTO posts (id, owner, kind, text, video_key, created) VALUES (?,?,?,?,?,?)")
          .bind(id, me.email, clip(b.kind, 20) || "Clipe", clip(b.text, 500), b.video_key || "", Date.now()).run();
        if (!old && b.video_key) { try { await fanout(env, me, "Novo clipe no Mix"); } catch (_) {} }
        return json({ ok: true });
      }
      if (path.startsWith("/posts/") && m === "DELETE") {
        const id = decodeURIComponent(path.slice(7));
        const p = await env.DB.prepare("SELECT owner, video_key FROM posts WHERE id = ?").bind(id).first();
        if (!p) return json({ ok: true });
        if (p.owner !== me.email) return fail("proibido", 403);
        await env.DB.batch([env.DB.prepare("DELETE FROM posts WHERE id = ?").bind(id), env.DB.prepare("DELETE FROM clip_views WHERE post_id = ?").bind(id), env.DB.prepare("DELETE FROM comments WHERE post_id = ?").bind(id)]);
        await dropFiles(env, [p.video_key]);
        return json({ ok: true });
      }

      // ── trocar a senha (confere a antiga, e desconecta os outros aparelhos) ──
      if (path === "/password" && m === "POST") {
        const b = await req.json();
        const oldP = clip(b.old, 200), newP = clip(b.new, 200);
        if (newP.length < 4) return fail("senha nova inválida");
        const acc = await env.DB.prepare("SELECT salt, hash FROM accounts WHERE email = ?").bind(me.email).first();
        if (!acc || (await hashPass(oldP, acc.salt)) !== acc.hash) return fail("senha atual incorreta", 401);
        const salt = rand(16);
        const tok = (req.headers.get("authorization") || "").slice(7);
        await env.DB.batch([
          env.DB.prepare("UPDATE accounts SET salt = ?, hash = ? WHERE email = ?").bind(salt, await hashPass(newP, salt), me.email),
          env.DB.prepare("DELETE FROM sessions WHERE email = ? AND token != ?").bind(me.email, tok)
        ]);
        return json({ ok: true });
      }

      // ── excluir a conta e tudo que ela publicou ──
      if (path === "/account" && m === "DELETE") {
        const keys = [];
        const a = await env.DB.prepare("SELECT photo_key FROM accounts WHERE email = ?").bind(me.email).first();
        if (a) keys.push(a.photo_key);
        for (const r of (await env.DB.prepare("SELECT audio_key, cover_key FROM tracks WHERE owner = ?").bind(me.email).all()).results) keys.push(r.audio_key, r.cover_key);
        for (const r of (await env.DB.prepare("SELECT cover_key FROM albums WHERE owner = ?").bind(me.email).all()).results) keys.push(r.cover_key);
        for (const r of (await env.DB.prepare("SELECT video_key FROM posts WHERE owner = ?").bind(me.email).all()).results) keys.push(r.video_key);
        await env.DB.batch([
          env.DB.prepare("DELETE FROM plays WHERE email = ? OR track_id IN (SELECT id FROM tracks WHERE owner = ?)").bind(me.email, me.email),
          env.DB.prepare("DELETE FROM clip_views WHERE email = ? OR post_id IN (SELECT id FROM posts WHERE owner = ?)").bind(me.email, me.email),
          env.DB.prepare("DELETE FROM comments WHERE email = ? OR post_id IN (SELECT id FROM posts WHERE owner = ?)").bind(me.email, me.email),
          env.DB.prepare("DELETE FROM tracks WHERE owner = ?").bind(me.email),
          env.DB.prepare("DELETE FROM albums WHERE owner = ?").bind(me.email),
          env.DB.prepare("DELETE FROM posts WHERE owner = ?").bind(me.email),
          env.DB.prepare("DELETE FROM sessions WHERE email = ?").bind(me.email),
          env.DB.prepare("DELETE FROM notifs WHERE email = ?").bind(me.email),
          env.DB.prepare("DELETE FROM follows WHERE follower = ? OR artist_uid = ?").bind(me.email, me.uid),
          env.DB.prepare("DELETE FROM accounts WHERE email = ?").bind(me.email)
        ]);
        await dropFiles(env, keys);
        return json({ ok: true });
      }

      // ── 1 play / 1 visualização por pessoa ──
      if ((path.startsWith("/follow/") || path.startsWith("/unfollow/")) && m === "POST") {
        const uid = clip(decodeURIComponent(path.slice(path.startsWith("/follow/") ? 8 : 10)), 40);
        if (!uid || uid === me.uid) return json({ ok: true });
        if (path.startsWith("/unfollow/")) {
          await env.DB.prepare("DELETE FROM follows WHERE follower = ? AND artist_uid = ?").bind(me.email, uid).run();
          return json({ ok: true });
        }
        const r = await env.DB.prepare("INSERT OR IGNORE INTO follows (follower, artist_uid, created) VALUES (?,?,?)").bind(me.email, uid, Date.now()).run();
        if (r.meta.changes > 0) {
          const target = await env.DB.prepare("SELECT email FROM accounts WHERE uid = ?").bind(uid).first();
          if (target) { try { await notify(env, target.email, "follow", "Novo seguidor", (await nameOf(env, me.email)) + " começou a te seguir"); } catch (_) {} }
        }
        return json({ ok: true });
      }
      if (path === "/notifs" && m === "GET") {
        const after = parseInt(url.searchParams.get("after") || "-1", 10);
        if (!(after >= 0)) {
          // primeira vez neste aparelho: não mostra o passado, só marca o ponto de partida
          await env.DB.prepare("DELETE FROM notifs WHERE created < ?").bind(Date.now() - 30 * 86400000).run();
          const mx = await env.DB.prepare("SELECT COALESCE(MAX(id), 0) AS mx FROM notifs").first();
          return json({ last: mx.mx, items: [] });
        }
        const rows = await env.DB.prepare("SELECT id, kind, title, body, created FROM notifs WHERE email = ? AND id > ? ORDER BY id LIMIT 30").bind(me.email, after).all();
        const items = rows.results;
        return json({ last: items.length ? items[items.length - 1].id : after, items });
      }
      if (path.startsWith("/comments/") && m === "POST") {
        const pid = clip(decodeURIComponent(path.slice(10)), 40);
        const b = await req.json();
        const text = clip(b.text, 300).trim();
        if (!text) return fail("comentário vazio");
        const post = await env.DB.prepare("SELECT owner FROM posts WHERE id = ?").bind(pid).first();
        if (!post) return fail("esse clipe ainda não está publicado", 404);
        const recent = await env.DB.prepare("SELECT 1 AS x FROM comments WHERE email = ? AND created > ?").bind(me.email, Date.now() - 3000).first();
        if (recent) return fail("espere um instante", 429);
        const id = rand(8);
        await env.DB.prepare("INSERT INTO comments (id, post_id, email, text, created) VALUES (?,?,?,?,?)").bind(id, pid, me.email, text, Date.now()).run();
        if (post.owner !== me.email) { try { await notify(env, post.owner, "comment", await nameOf(env, me.email), "comentou no seu clipe: " + clip(text, 80)); } catch (_) {} }
        return json({ ok: true, id });
      }
      if (path.startsWith("/comments/") && m === "DELETE") {
        const id = clip(decodeURIComponent(path.slice(10)), 40);
        const cm = await env.DB.prepare("SELECT c.email, p.owner FROM comments c LEFT JOIN posts p ON p.id = c.post_id WHERE c.id = ?").bind(id).first();
        if (!cm) return json({ ok: true });
        if (cm.email !== me.email && cm.owner !== me.email) return fail("proibido", 403);
        await env.DB.prepare("DELETE FROM comments WHERE id = ?").bind(id).run();
        return json({ ok: true });
      }
      if (path === "/waitlist" && m === "POST") {
        await env.DB.prepare("INSERT OR IGNORE INTO waitlist (email, created) VALUES (?, ?)").bind(me.email, Date.now()).run();
        return json({ ok: true });
      }
      if (path.startsWith("/play/") && m === "POST") {
        const id = decodeURIComponent(path.slice(6));
        const r = await env.DB.prepare("INSERT OR IGNORE INTO plays (track_id, email) SELECT id, ? FROM tracks WHERE id = ?").bind(me.email, id).run();
        if (r.meta.changes > 0) {
          await env.DB.prepare("UPDATE tracks SET plays = plays + 1 WHERE id = ?").bind(id).run();
          try {
            const tr = await env.DB.prepare("SELECT owner, title, plays FROM tracks WHERE id = ?").bind(id).first();
            if (tr && tr.owner !== me.email && MILESTONES.includes(tr.plays)) await notify(env, tr.owner, "milestone", "Marco de ouvidas", "“" + tr.title + "” chegou a " + tr.plays + " ouvidas");
          } catch (_) {}
        }
        return json({ ok: true });
      }
      if (path.startsWith("/view/") && m === "POST") {
        const id = decodeURIComponent(path.slice(6));
        const r = await env.DB.prepare("INSERT OR IGNORE INTO clip_views (post_id, email) SELECT id, ? FROM posts WHERE id = ?").bind(me.email, id).run();
        if (r.meta.changes > 0) await env.DB.prepare("UPDATE posts SET views = views + 1 WHERE id = ?").bind(id).run();
        return json({ ok: true });
      }

      return fail("não encontrado", 404);
    } catch (e) {
      return fail("erro no servidor", 500);
    }
  },
};

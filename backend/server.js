const http = require("node:http");

const PORT = Number(process.env.PORT || 3000);
const API_KEY = process.env.AI_API_KEY || "";
const BASE_URL = (process.env.AI_BASE_URL || "https://api.openai.com/v1").replace(/\/$/, "");
const MODEL = process.env.AI_MODEL || "gpt-4o-mini";
const hits = new Map();

function send(res, code, data) {
  res.writeHead(code, { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" });
  res.end(JSON.stringify(data));
}

const server = http.createServer(async (req, res) => {
  if (req.method === "GET" && req.url === "/health") return send(res, 200, { ok: true });
  if (req.method !== "POST" || req.url !== "/api/reply") return send(res, 404, { error: "not_found" });

  const ip = req.socket.remoteAddress || "unknown";
  const now = Date.now();
  const recent = (hits.get(ip) || []).filter(t => now - t < 60000);
  if (recent.length >= 12) return send(res, 429, { error: "rate_limited" });
  recent.push(now); hits.set(ip, recent);

  if (!API_KEY) return send(res, 503, { error: "AI_API_KEY_not_configured" });
  let raw = "";
  for await (const chunk of req) {
    raw += chunk;
    if (raw.length > 16000) return send(res, 413, { error: "payload_too_large" });
  }

  try {
    const input = JSON.parse(raw || "{}");
    const message = String(input.message || "").slice(0, 5000);
    const context = String(input.context || "").slice(0, 2000);
    const tone = String(input.tone || "Natural").slice(0, 40);
    if (!message.trim()) return send(res, 400, { error: "message_required" });

    const prompt = [
      "Ayuda a redactar una respuesta auténtica, respetuosa y natural a un mensaje.",
      "No manipules, presiones ni intentes generar dependencia emocional. No inventes hechos.",
      "Usa el tono solicitado sin perder el respeto. Devuelve solo el texto sugerido.",
      "Tono: " + tone,
      "Contexto: " + context,
      "Mensaje recibido: " + message
    ].join("\n\n");

    const upstream = await fetch(BASE_URL + "/chat/completions", {
      method: "POST",
      headers: { "authorization": "Bearer " + API_KEY, "content-type": "application/json" },
      body: JSON.stringify({
        model: MODEL,
        messages: [
          { role: "system", content: "Eres Noctis, un asistente de escritura claro y respetuoso." },
          { role: "user", content: prompt }
        ],
        temperature: 0.7,
        max_tokens: 350
      }),
      signal: AbortSignal.timeout(25000)
    });
    if (!upstream.ok) return send(res, 502, { error: "upstream_unavailable" });
    const data = await upstream.json();
    const reply = data.choices?.[0]?.message?.content?.trim();
    if (!reply) return send(res, 502, { error: "empty_model_response" });
    return send(res, 200, { reply });
  } catch {
    return send(res, 400, { error: "invalid_request" });
  }
});

server.listen(PORT, "0.0.0.0", () => console.log("Noctis API listening on " + PORT));

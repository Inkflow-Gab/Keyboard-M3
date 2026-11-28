/* @plugin
{
  "id": "builtin.fx-presets",
  "name": "Эффекты нажатий",
  "version": "1.0",
  "author": "Expressive Keyboard",
  "description": "Готовые эффекты: искры, конфетти, сакура, огонь, звёздочки и волна по клавиатуре. Выберите один — и всё. Свои параметры не нужны, но их можно поменять в «Тонкой настройке».",
  "icon": "✨",
  "enabledByDefault": false,
  "permissions": [],
  "config": [
    { "type": "tab", "title": "Эффект" },
    { "id": "effect", "title": "Что происходит при нажатии", "type": "choice", "default": "sparks",
      "choices": [
        { "id": "off", "title": "Без эффекта" },
        { "id": "sparks", "title": "✨ Искры" },
        { "id": "confetti", "title": "🎉 Конфетти" },
        { "id": "sakura", "title": "🌸 Сакура" },
        { "id": "fire", "title": "🔥 Огонь" },
        { "id": "stars", "title": "⭐ Звёздочки" },
        { "id": "wave", "title": "🌊 Волна" },
        { "id": "void", "title": "🌌 Void — фиолетовый дым" }
      ],
      "description": "«Волна» работает на Android 13 и новее: клавиатура колышется от нажатий" },

    { "type": "tab", "title": "Тонкая настройка" },
    { "id": "amount", "title": "Сколько частиц", "type": "slider", "min": 4, "max": 60, "step": 2, "default": 18, "showIf": "!effect=off" },
    { "id": "size", "title": "Размер частиц", "type": "slider", "min": 1, "max": 12, "step": 1, "default": 4, "showIf": "!effect=off" },
    { "id": "life", "title": "Время жизни, с", "type": "slider", "min": 0, "max": 4, "step": 1, "default": 1, "showIf": "!effect=off" },
    { "id": "gravity", "title": "Тяжесть", "type": "slider", "min": 0, "max": 2000, "step": 100, "default": 600, "showIf": "!effect=off" },
    { "id": "keySpray", "title": "Искры от клавиш", "type": "toggle", "default": true,
      "description": "Частицы летят из-под нажатой клавиши, а не только из-под пальца" },
    { "type": "section", "title": "Void", "collapsed": true },
    { "id": "void_alpha", "title": "Плотность дыма", "type": "slider", "min": 20, "max": 100, "step": 5, "default": 100,
      "showIf": "effect=void", "description": "Насколько плотно дым закрывает фон" },
    { "id": "void_embers", "title": "Тлеющие искры", "type": "toggle", "default": true, "showIf": "effect=void",
      "description": "Медленные фиолетовые искры поднимаются вверх" },
    { "id": "void_theme", "title": "Тёмная палитра клавиш", "type": "toggle", "default": false, "showIf": "effect=void",
      "description": "Клавиши становятся почти чёрными с сиреневым акцентом — как в теме Void" },

    { "type": "tab", "title": "Пресеты" },
    { "id": "presetSparks", "type": "preset", "title": "✨ Искры", "values": { "effect": "sparks", "amount": 18, "size": 4, "life": 1, "gravity": 600 } },
    { "id": "presetConfetti", "type": "preset", "title": "🎉 Конфетти", "values": { "effect": "confetti", "amount": 28, "size": 6, "life": 2, "gravity": 900 } },
    { "id": "presetSakura", "type": "preset", "title": "🌸 Сакура", "values": { "effect": "sakura", "amount": 12, "size": 7, "life": 3, "gravity": 220 } },
    { "id": "presetFire", "type": "preset", "title": "🔥 Огонь", "values": { "effect": "fire", "amount": 20, "size": 5, "life": 0, "gravity": -700 } },
    { "id": "presetCalm", "type": "preset", "title": "Только волна (Android 13+)", "values": { "effect": "wave", "amount": 10 } },
    { "id": "presetVoid", "type": "preset", "title": "🌌 Void", "values": { "effect": "void", "void_alpha": 100, "void_embers": true, "void_theme": true } },
    { "id": "presetOff", "type": "preset", "title": "Выключить", "values": { "effect": "off" } }
  ]
}
*/

// Цвета и характер частиц для каждого эффекта. Всё, что не задано здесь,
// берётся из «Тонкой настройки» выше.
var STYLES = {
  sparks: {
    colors: ["#FFD54F", "#FFB300", "#FFF8E1"],
    speed: 260, spread: 360, emitOnTouch: 6, layer: "overlay", life: 0.8, fade: true
  },
  confetti: {
    colors: ["#FF5252", "#FFD740", "#69F0AE", "#40C4FF", "#E040FB"],
    speed: 320, spread: 360, emitOnTouch: 4, layer: "overlay", bounce: 0.4, fade: true
  },
  sakura: {
    colors: ["#FFC1E3", "#F8BBD0", "#FFE4F1", "#FFFFFF"],
    speed: 120, spread: 200, emitOnTouch: 2, layer: "overlay", drag: 1.2, fade: true
  },
  fire: {
    colors: ["#FF6D00", "#FF9100", "#FFC400", "#FF3D00"],
    speed: 90, spread: 120, emitOnTouch: 3, layer: "overlay", fade: true
  },
  stars: {
    colors: ["#FFFFFF", "#B3E5FC", "#FFF59D"],
    speed: 240, spread: 360, emitOnTouch: 3, layer: "overlay", fade: true
  }
};

// Мягкая волна: клавиатура колышется, а не сдвигается целиком.
var WAVE = [
  "uniform shader content; uniform float iTime; uniform float power;",
  "half4 main(float2 p) {",
  "  float w = sin(p.y * 0.030 + iTime * 2.2) + 0.5 * sin(p.x * 0.018 - iTime * 1.4);",
  "  p.x += w * power;",
  "  return content.eval(p);",
  "}"
].join("\n");


// ---------------------------------------------------------------------------
// VOID: фиолетовый дым + тлеющие искры (Android 13+)
// Дым — это фрактальный шум (fbm) с плавным «дыханием» и двумя вихрями,
// искры — настоящие частицы движка, они всплывают и гаснут.
// ---------------------------------------------------------------------------
var VOID_SMOKE = [
  "uniform shader content;",
  "uniform float iTime;",
  "uniform float2 iResolution;",
  "uniform float3 iTouch;",
  "uniform float density;",
  "",
  "float hash(float2 p) {",
  "  p = fract(p * float2(123.34, 456.21));",
  "  p += dot(p, p + 45.32);",
  "  return fract(p.x * p.y);",
  "}",
  "",
  "float noise(float2 p) {",
  "  float2 i = floor(p);",
  "  float2 f = fract(p);",
  "  float2 u = f * f * (3.0 - 2.0 * f);",
  "  float a = hash(i);",
  "  float b = hash(i + float2(1.0, 0.0));",
  "  float c = hash(i + float2(0.0, 1.0));",
  "  float d = hash(i + float2(1.0, 1.0));",
  "  return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);",
  "}",
  "",
  "float fbm(float2 p) {",
  "  float v = 0.0;",
  "  float amp = 0.5;",
  "  for (int i = 0; i < 5; i++) {",
  "    v += amp * noise(p);",
  "    p = p * 2.03 + float2(11.7, 5.3);",
  "    amp *= 0.5;",
  "  }",
  "  return v;",
  "}",
  "",
  "half4 main(float2 p) {",
  "  float2 uv = p / max(iResolution.y, 1.0);",
  "  float t = iTime * 0.16;",
  "  // два медленных вихря: дым не просто сдвигается, а закручивается",
  "  float2 warp = float2(",
  "    sin(uv.y * 3.1 + t * 1.3) + 0.5 * cos(uv.x * 2.3 - t),",
  "    cos(uv.x * 2.7 - t * 0.9) + 0.5 * sin(uv.y * 2.1 + t * 1.2)",
  "  );",
  "  float2 q = uv * 2.4 + warp * 0.55;",
  "  float smoke = fbm(q + float2(0.0, -t * 1.4));",
  "  float veins = fbm(float2(q.x * 1.7, q.y * 2.3) + smoke * 1.8 + t * 0.5);",
  "  float body = smoothstep(0.35, 0.95, smoke * 0.65 + veins * 0.55);",
  "",
  "  // палитра: почти чёрный -> индиго -> фиолетовый -> сиреневый край",
  "  float3 deep = float3(0.035, 0.015, 0.075);",
  "  float3 violet = float3(0.29, 0.10, 0.62);",
  "  float3 lilac = float3(0.72, 0.52, 1.0);",
  "  float3 col = mix(deep, violet, smoothstep(0.0, 0.65, body));",
  "  col = mix(col, lilac, smoothstep(0.72, 1.0, body) * 0.85);",
  "",
  "  // свечение под пальцем: дым расступается и подсвечивается",
  "  if (iTouch.z > 0.5) {",
  "    float2 d = p - iTouch.xy;",
  "    float glow = exp(-dot(d, d) / (iResolution.y * iResolution.y * 0.018));",
  "    col += lilac * glow * 0.55;",
  "  }",
  "",
  "  // мягкая виньетка: дым гуще у краёв, в центре клавиатура читается",
  "  float2 c = (p / max(iResolution, 1.0)) - 0.5;",
  "  col *= 0.72 + 0.28 * (1.0 - smoothstep(0.25, 0.85, length(c)));",
  "",
  "  // дым полупрозрачный: сквозь него видно фон и клавиши",
  "  return half4(half3(col), half(clamp(body, 0.0, 1.0) * density));",
  "}"
].join("\n");

var VOID_COLORS = [
  ["color_key", "#141021"],
  ["color_key_text", "#E8DEFF"],
  ["color_func", "#221A38"],
  ["color_func_text", "#CBAFFF"],
  ["color_accent", "#7C4DFF"],
  ["color_accent_text", "#FFFFFF"],
  ["color_background", "#0B0616"]
];

/** Вернуть цвета, которые были до Void (0 — «авто», так их и хранит клавиатура). */
function restoreVoidColors(saved) {
  Object.keys(saved).forEach(function (key) {
    var v = saved[key];
    // null/undefined — настройку не трогали; 0 — авто из темы
    kb.settings.set(key, (typeof v === "number") ? v : 0);
  });
  kb.storage.remove("void_saved_colors");
}

function voidDensity() {
  var d = number("void_alpha", 100);
  return Math.min(1, Math.max(0.2, d / 100));
}

function applyVoid() {
  if (!kb.supports("postEffect")) return false;
  kb.postEffect({ src: VOID_SMOKE, uniforms: { density: voidDensity() } });

  if (kb.config("void_embers")) {
    kb.particles.set("void", {
      max: 900,
      size: 2,
      colors: ["#B388FF", "#7C4DFF", "#E1BEE7", "#4527A0"],
      gravity: -60,
      drag: 0.25,
      life: 3.5,
      fade: true,
      layer: "overlay",
      bounds: "kill",
      rate: 16,
      rateX: 0,
      rateY: 0,
      rateW: 480,
      rateH: 60,
      speed: 20,
      angle: -90,
      spread: 30
    });
  } else {
    kb.particles.remove("void");
  }

  // тёмная палитра клавиш: почти чёрные плашки и сиреневый акцент — как в теме Void.
  // kb.settings.set задаёт по одному ключу, поэтому colours идут списком.
  // Прежние цвета запоминаем: при смене эффекта вернём их, чтобы не осталась чужая палитра.
  var saved = kb.storage.get("void_saved_colors", null);
  if (kb.config("void_theme")) {
    if (saved === null) {
      saved = {};
      ["color_key", "color_key_text", "color_func", "color_func_text", "color_accent", "color_accent_text", "color_background"]
        .forEach(function (key) { saved[key] = kb.settings.get(key); });
      kb.storage.set("void_saved_colors", saved);
    }
    VOID_COLORS.forEach(function (pair) { kb.settings.set(pair[0], pair[1]); });
  } else if (saved !== null) {
    restoreVoidColors(saved);
  }
  return true;
}

function number(id, fallback) {
  var v = kb.config(id);
  return typeof v === "number" ? v : fallback;
}

function apply() {
  // эффект всегда один: сначала убираем предыдущий
  kb.particles.remove("fx");
  kb.particles.remove("void");

  var effect = kb.config("effect");
  if (!effect || effect === "off") {
    kb.postEffect(null);
    return;
  }

  if (effect !== "void") {
    var prev = kb.storage.get("void_saved_colors", null);
    if (prev !== null) restoreVoidColors(prev);
  }
  if (effect === "void") {
    kb.particles.remove("fx");
    // Void живёт только на Android 13+; на старых — плотный фиолетовый дым без шейдера
    if (!applyVoid()) {
      kb.particles.set("void", {
        max: 2000, size: 9, color: "#66452A9E", liquid: true, gravity: 300, tilt: 700,
        drag: 0.3, life: 0, fade: true, layer: "overlay", bounds: "bounce",
        touchForce: 2500, touchRadius: 90, collideKeys: false
      });
      kb.particles.emit("void", { count: 1400, x: 0, y: 0, w: 400, h: 200 });
    }
    return;
  }
  if (effect === "wave") {
    // на Android 13+ клавиатура действительно колышется; на старых — хотя бы искры
    if (kb.supports("postEffect")) {
      kb.postEffect({ src: WAVE, uniforms: { power: 2 + number("amount", 18) / 8 } });
      return;
    }
    effect = "sparks";
  }
  kb.postEffect(null);

  var style = STYLES[effect] || STYLES.sparks;
  var life = number("life", 1);
  var isFire = effect === "fire";
  kb.particles.set("fx", {
    max: 4000,
    size: number("size", 4),
    colors: style.colors,
    gravity: number("gravity", 600),
    speed: style.speed,
    drag: style.drag || 0,
    bounce: style.bounce || 0,
    life: isFire ? 0 : life,
    fade: style.fade !== false,
    layer: style.layer || "overlay",
    emitOnTouch: style.emitOnTouch || 0,
    collideKeys: false,
    bounds: "kill"
  });
}

// Частицы ровно из-под нажатой клавиши: событие point приходит с её координатами (dp).
// Разрешений не нужно — это только место, где нажали, а не набранный текст.
kb.on("point", function (e) {
  if (!kb.config("keySpray")) return;
  var effect = kb.config("effect");
  if (!effect || effect === "off" || effect === "wave" || effect === "void") return;
  var style = STYLES[effect] || STYLES.sparks;
  var amount = Math.max(2, Math.round(number("amount", 18) / 2));
  // e.x и e.y уже в тех же dp, что и клавиатура, — пересчитывать не нужно
  kb.particles.emit("fx", {
    count: amount,
    x: e.x,
    y: e.y,
    w: 2,
    h: 2,
    speed: style.speed,
    angle: -90,
    spread: effect === "fire" ? 40 : 140
  });
});

kb.on("option", function (e) {
  if (e.id === "effect" || e.id === "amount" || e.id === "size" || e.id === "life" || e.id === "gravity" ||
      e.id === "void_alpha" || e.id === "void_embers" || e.id === "void_theme") apply();
  if (e.id === "keySpray") return;
  // нажали пресет: kb.config уже содержит новые значения
  if (e.id && e.id.indexOf("preset") === 0) apply();
});

kb.on("show", apply);
apply();

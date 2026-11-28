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
        { "id": "wave", "title": "🌊 Волна" }
      ],
      "description": "«Волна» работает на Android 13 и новее: клавиатура колышется от нажатий" },

    { "type": "tab", "title": "Тонкая настройка" },
    { "id": "amount", "title": "Сколько частиц", "type": "slider", "min": 4, "max": 60, "step": 2, "default": 18, "showIf": "!effect=off" },
    { "id": "size", "title": "Размер частиц", "type": "slider", "min": 1, "max": 12, "step": 1, "default": 4, "showIf": "!effect=off" },
    { "id": "life", "title": "Время жизни, с", "type": "slider", "min": 0, "max": 4, "step": 1, "default": 1, "showIf": "!effect=off" },
    { "id": "gravity", "title": "Тяжесть", "type": "slider", "min": 0, "max": 2000, "step": 100, "default": 600, "showIf": "!effect=off" },
    { "id": "keySpray", "title": "Искры от клавиш", "type": "toggle", "default": true,
      "description": "Частицы летят из-под нажатой клавиши, а не только из-под пальца" },

    { "type": "tab", "title": "Пресеты" },
    { "id": "presetSparks", "type": "preset", "title": "✨ Искры", "values": { "effect": "sparks", "amount": 18, "size": 4, "life": 1, "gravity": 600 } },
    { "id": "presetConfetti", "type": "preset", "title": "🎉 Конфетти", "values": { "effect": "confetti", "amount": 28, "size": 6, "life": 2, "gravity": 900 } },
    { "id": "presetSakura", "type": "preset", "title": "🌸 Сакура", "values": { "effect": "sakura", "amount": 12, "size": 7, "life": 3, "gravity": 220 } },
    { "id": "presetFire", "type": "preset", "title": "🔥 Огонь", "values": { "effect": "fire", "amount": 20, "size": 5, "life": 0, "gravity": -700 } },
    { "id": "presetCalm", "type": "preset", "title": "Только волна (Android 13+)", "values": { "effect": "wave", "amount": 10 } },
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

function number(id, fallback) {
  var v = kb.config(id);
  return typeof v === "number" ? v : fallback;
}

function apply() {
  // эффект всегда один: сначала убираем предыдущий
  kb.particles.remove("fx");

  var effect = kb.config("effect");
  if (!effect || effect === "off") {
    kb.postEffect(null);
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
  if (!effect || effect === "off" || effect === "wave") return;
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
  if (e.id === "effect" || e.id === "amount" || e.id === "size" || e.id === "life" || e.id === "gravity") apply();
  if (e.id === "keySpray") return;
  // нажали пресет: kb.config уже содержит новые значения
  if (e.id && e.id.indexOf("preset") === 0) apply();
});

kb.on("show", apply);
apply();

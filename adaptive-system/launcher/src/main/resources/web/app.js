"use strict";

const $ = id => document.getElementById(id);
const sections = {resumen: "Resumen", simulador: "Simulador", dispositivos: "Dispositivos", historial: "Historial"};
const modes = {
  ECO_ENERGIA: {label: "ECO", cls: "eco", icon: "leaf", color: "green", lang: "Java"},
  performance: {label: "Performance", cls: "performance", icon: "gauge", color: "gold", lang: "Java"},
  "adaptive-scala": {label: "Adaptive", cls: "adaptive", icon: "thermo", color: "gray", lang: "Scala"}
};
const number = new Intl.NumberFormat("es-PE", {maximumFractionDigits: 2});
const date = new Intl.DateTimeFormat("es-PE", {dateStyle: "short", timeStyle: "short"});
const watts = n => `${number.format(n)} W`;
const pct = n => `${number.format(n)} %`;
const temp = n => `${number.format(n)} °C`;
const state = {devices: [], records: [], deviceId: null, recordId: null};
const ns = "http://www.w3.org/2000/svg";

function el(tag, content, cls) {
  const item = document.createElement(tag);
  if (content !== undefined) item.textContent = content;
  if (cls) item.className = cls;
  return item;
}

function svg(tag, attrs, content) {
  const item = document.createElementNS(ns, tag);
  Object.entries(attrs).forEach(([key, value]) => item.setAttribute(key, value));
  if (content !== undefined) item.textContent = content;
  return item;
}

function icon(id) {
  const image = svg("svg", {class: "icon", "aria-hidden": "true"});
  image.append(svg("use", {href: `#i-${id}`}));
  return image;
}

function badge(id) {
  const mode = modes[id];
  return el("span", mode?.label || id, `badge ${mode?.cls || ""}`);
}

function navigate() {
  const hash = location.hash.slice(1);
  const page = Object.hasOwn(sections, hash) ? hash : "resumen";
  document.querySelectorAll(".page").forEach(section => { section.hidden = section.id !== page; });
  document.querySelectorAll("[data-page]").forEach(link => {
    if (link.dataset.page === page) link.setAttribute("aria-current", "page");
    else link.removeAttribute("aria-current");
  });
  $("breadcrumb").textContent = sections[page];
}

function notify(message, error = false) {
  const notice = $("notice");
  notice.hidden = false;
  notice.classList.toggle("error", error);
  notice.textContent = message;
  window.scrollTo({top: 0, behavior: "smooth"});
}

function connection(ok) {
  const status = $("connection");
  status.classList.toggle("offline", !ok);
  status.replaceChildren(el("i"), document.createTextNode(ok ? " SQLite conectado" : " Sin conexión"));
}

async function api(path, method = "GET", body) {
  const options = {method};
  if (body !== undefined) {
    options.headers = {"Content-Type": "application/json"};
    options.body = JSON.stringify(body);
  }
  let response;
  try {
    response = await fetch("/api/" + path, options);
  } catch {
    connection(false);
    throw new Error("No hay conexión con HelioControl. Comprueba que el servidor siga abierto.");
  }
  if (response.status === 204) return;
  const data = await response.json();
  if (!response.ok) throw new Error(data.mensaje || "No se pudo completar la operación.");
  return data;
}

async function withButton(button, action) {
  if (button.disabled) return;
  button.disabled = true;
  $("notice").hidden = true;
  try {
    await action();
  } catch (error) {
    notify(error.message, true);
  } finally {
    button.disabled = false;
  }
}

function addRow(table, ...values) {
  const row = el("tr");
  for (const value of values) {
    const td = el("td");
    if (value instanceof Node) td.append(value);
    else td.textContent = value;
    row.append(td);
  }
  table.append(row);
}

function emptyRow(table, columns, message) {
  const row = el("tr"), cell = el("td", message, "empty");
  cell.colSpan = columns;
  row.append(cell);
  table.append(row);
}

function twoLines(primary, secondary) {
  const node = el("div");
  node.append(el("strong", primary), el("small", secondary));
  return node;
}

function actions(...definitions) {
  const group = el("div", undefined, "table-actions");
  for (const [label, callback, danger] of definitions) {
    const button = el("button", label, danger ? "danger" : "");
    button.type = "button";
    button.addEventListener("click", () => withButton(button, callback));
    group.append(button);
  }
  return group;
}

function renderOverview() {
  const latest = state.records[0];
  $("k-original").textContent = latest ? watts(latest.potenciaOriginal) : "—";
  $("k-final").textContent = latest ? watts(latest.potenciaFinal) : "—";
  $("k-save").textContent = latest ? pct(latest.ahorroPorcentaje) : "—";
  $("k-count").textContent = number.format(state.records.length);
  const table = $("recent");
  table.replaceChildren();
  for (const r of state.records.slice(0, 4)) {
    addRow(table, twoLines(r.escenario, r.dispositivoNombre), badge(r.estrategia),
      pct(r.carga), temp(r.temperatura), pct(r.ahorroPorcentaje));
  }
  if (!table.childElementCount) emptyRow(table, 5, "Aún no hay ejecuciones guardadas.");
  renderChart(state.records.slice(0, 7).reverse());
}

function renderChart(records) {
  const chart = $("power-chart");
  chart.replaceChildren();
  if (!records.length) {
    chart.append(el("p", "Ejecuta los escenarios de demostración para comparar sus resultados.", "empty"));
    return;
  }
  const canvas = svg("svg", {viewBox: "0 0 510 172", role: "img", "aria-label": "Potencia original y optimizada en vatios"});
  const peak = Math.max(1, ...records.map(record => record.potenciaOriginal));
  const step = 10 ** Math.floor(Math.log10(peak)) / 2;
  const top = Math.ceil(peak / step) * step;
  for (let i = 0; i <= 4; i++) {
    const y = 12 + 33 * i;
    canvas.append(svg("line", {x1: 55, y1: y, x2: 500, y2: y, class: "axis"}));
    canvas.append(svg("text", {x: 49, y: y + 4, "text-anchor": "end"}, number.format(top * (1 - i / 4))));
  }
  const width = 445 / records.length;
  records.forEach((r, i) => {
    const x = 55 + width * (i + 0.5);
    const barWidth = Math.min(width / 4, 23);
    for (const [val, offset, cls, name] of [[r.potenciaOriginal, -barWidth - 2, "bar-original", "Original"],
      [r.potenciaFinal, 2, "bar-final", "Optimizada"]]) {
      const height = 132 * val / top;
      const bar = svg("rect", {x: x + offset, y: 144 - height, width: barWidth, height, rx: 3, class: cls});
      bar.append(svg("title", {}, `#${r.id} · ${name}: ${watts(val)}`));
      canvas.append(bar);
    }
    canvas.append(svg("text", {x, y: 163, "text-anchor": "middle"}, `#${r.id}`));
  });
  chart.append(canvas);
}

function renderMeta(meta) {
  const rules = meta.reglas;
  const hints = {
    ECO_ENERGIA: `Carga por debajo de ${pct(rules.cargaEco)}`,
    performance: `Carga desde ${pct(rules.cargaPerformance)} con temperatura apta`,
    "adaptive-scala": `Ajuste intermedio y temperatura desde ${temp(rules.temperaturaAlta)}, si admite la carga`
  };
  const strategyList = $("strategies");
  strategyList.replaceChildren();
  for (const [id, mode] of Object.entries(modes)) {
    const row = el("div", undefined, "strategy-row");
    const tile = el("div", undefined, `metric-icon ${mode.color}`);
    const text = el("div");
    tile.append(icon(mode.icon));
    text.append(el("strong", mode.label), el("p", hints[id]));
    row.append(tile, text, el("span", mode.lang, "strategy-lang"));
    strategyList.append(row);
  }
  const scenarios = $("scenario-list");
  scenarios.replaceChildren();
  for (const scenario of meta.escenarios) {
    const card = el("article", undefined, "card scenario");
    const run = el("button", "Ejecutar escenario", "button subtle");
    run.type = "button";
    run.dataset.demo = scenario.id;
    card.append(badge(scenario.esperado), el("h2", scenario.nombre), el("p", scenario.descripcion),
      el("p", [watts(scenario.potencia), pct(scenario.carga), temp(scenario.temperatura)].join(" · "), "scenario-readings"), run);
    scenarios.append(card);
  }
}

function renderDevices() {
  const table = $("device-rows");
  table.replaceChildren();
  const select = $("device-select"), selection = select.value;
  select.replaceChildren(new Option("Entrada manual", ""));
  for (const d of state.devices) {
    select.add(new Option(d.nombre, d.id));
    addRow(table, el("strong", d.nombre), d.tipo || "—", watts(d.consumoVatios), actions(
      ["Editar", () => editDevice(d)],
      ["Eliminar", async () => {
        if (!confirm(`¿Eliminar «${d.nombre}»? Sus ejecuciones se conservarán.`)) return;
        await api(`dispositivos/${d.id}`, "DELETE");
        if (state.deviceId === d.id) resetDevice();
        await refresh();
        notify("Dispositivo eliminado.");
      }, true]));
  }
  if (!table.childElementCount) emptyRow(table, 4, "Todavía no has registrado dispositivos.");
  if (state.devices.some(d => String(d.id) === selection)) select.value = selection;
  linkedFields(false);
}

function linkedFields(useRatedPower) {
  const device = state.devices.find(d => String(d.id) === $("device-select").value);
  $("manual-fields").hidden = Boolean(device);
  $("sim-name").disabled = $("sim-type").disabled = Boolean(device);
  if (device && useRatedPower) $("sim-w").value = device.consumoVatios;
}

function editDevice(d) {
  state.deviceId = d.id;
  $("device-title").textContent = "Editar dispositivo";
  $("device-name").value = d.nombre;
  $("device-type").value = d.tipo;
  $("device-w").value = d.consumoVatios;
  $("device-reset").hidden = false;
  $("device-name").focus();
}

function resetDevice() {
  state.deviceId = null;
  $("device-title").textContent = "Nuevo dispositivo";
  $("device-form").reset();
  $("device-reset").hidden = true;
}

function editRecord(r) {
  state.recordId = r.id;
  $("sim-title").textContent = `Editar ejecución #${r.id}`;
  $("sim-submit").textContent = "Reevaluar y guardar";
  $("sim-reset").hidden = false;
  $("device-select").value = r.dispositivoId ?? "";
  $("sim-name").value = r.dispositivoNombre;
  $("sim-type").value = r.tipo;
  $("sim-w").value = r.potenciaOriginal;
  $("sim-load").value = r.carga;
  $("sim-temp").value = r.temperatura;
  linkedFields(false);
  location.hash = "simulador";
}

function resetSim() {
  state.recordId = null;
  $("sim-title").textContent = "Simulación manual";
  $("sim-submit").textContent = "Evaluar y guardar";
  $("sim-reset").hidden = true;
  $("sim-form").reset();
  linkedFields(false);
}

function renderResult(target, r) {
  target.replaceChildren(badge(r.estrategia), el("h3", r.escenario),
    el("p", r.dispositivoNombre), el("p", r.regla));
  const metrics = el("dl");
  for (const [label, val] of [["Potencia original", watts(r.potenciaOriginal)],
    ["Potencia optimizada", watts(r.potenciaFinal)], ["Ahorro estimado", pct(r.ahorroPorcentaje)],
    ["Tiempo reportado por el plugin", `${r.tiempoMs} ms`]]) {
    const item = el("div");
    item.append(el("dt", label), el("dd", val));
    metrics.append(item);
  }
  target.append(metrics, el("p", r.accion));
}

function renderHistory() {
  const filter = $("history-filter").value;
  const shown = state.records.filter(r => !filter || r.estrategia === filter);
  $("history-count").textContent = `${shown.length} de ${state.records.length} registros`;
  const table = $("history-rows");
  table.replaceChildren();
  for (const r of shown) {
    addRow(table, twoLines(r.escenario, `${date.format(new Date(r.fechaHora))} · ${r.dispositivoNombre}`),
      badge(r.estrategia), pct(r.carga), temp(r.temperatura), watts(r.potenciaFinal), pct(r.ahorroPorcentaje),
      actions(["Ver", () => {
        renderResult($("detail"), r);
        $("detail-dialog").showModal();
      }], ["Editar", () => editRecord(r)], ["Eliminar", async () => {
        if (!confirm(`¿Eliminar la ejecución #${r.id}?`)) return;
        await api(`registros/${r.id}`, "DELETE");
        if (state.recordId === r.id) resetSim();
        await refresh();
        notify("Ejecución eliminada.");
      }, true]));
  }
  if (!shown.length) emptyRow(table, 7, "No hay ejecuciones para mostrar.");
}

async function refresh() {
  const [devices, records] = await Promise.all([api("dispositivos"), api("registros")]);
  state.devices = devices;
  state.records = records;
  renderOverview();
  renderDevices();
  renderHistory();
  connection(true);
}

function listenForm(id, submit) {
  $(id).addEventListener("submit", event => {
    event.preventDefault();
    withButton(event.submitter, submit);
  });
}

listenForm("device-form", async () => {
  const id = state.deviceId;
  await api(id ? `dispositivos/${id}` : "dispositivos", id ? "PUT" : "POST", {
    nombre: $("device-name").value, tipo: $("device-type").value, consumoVatios: $("device-w").valueAsNumber
  });
  resetDevice();
  await refresh();
  notify("Dispositivo guardado.");
});

listenForm("sim-form", async () => {
  const id = state.recordId;
  const r = await api(id ? `registros/${id}` : "registros", id ? "PUT" : "POST", {
    dispositivoId: Number($("device-select").value) || null, dispositivoNombre: $("sim-name").value,
    tipo: $("sim-type").value, potencia: $("sim-w").valueAsNumber, carga: $("sim-load").valueAsNumber,
    temperatura: $("sim-temp").valueAsNumber
  });
  if (id) resetSim();
  renderResult($("result"), r);
  await refresh();
  notify(id ? "Ejecución actualizada." : "Simulación guardada.");
});

document.addEventListener("click", event => {
  const button = event.target.closest("button[data-demo]");
  if (!button) return;
  withButton(button, async () => {
    const records = await api("escenarios", "POST", {id: button.dataset.demo});
    renderResult($("result"), records.at(-1));
    await refresh();
    notify(records.length > 1 ? "Tres escenarios ejecutados y guardados." : "Escenario ejecutado y guardado.");
  });
});

$("device-select").addEventListener("change", () => linkedFields(true));
$("device-reset").addEventListener("click", resetDevice);
$("sim-reset").addEventListener("click", resetSim);
$("history-filter").addEventListener("change", renderHistory);
window.addEventListener("hashchange", () => {
  $("notice").hidden = true;
  navigate();
  window.scrollTo(0, 0);
});
navigate();
renderOverview();
renderDevices();
renderHistory();
Promise.all([api("meta").then(renderMeta), refresh()]).catch(error => {
  connection(false);
  notify(error.message, true);
});
